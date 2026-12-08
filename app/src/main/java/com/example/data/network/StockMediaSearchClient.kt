package com.example.data.network

import android.util.Log
import com.example.domain.model.StockMediaItem
import com.example.domain.model.StockMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "StockMediaSearchClient"

class StockMediaSearchClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "ClipFlowAndroid/1.0 (https://example.com; contact@clipflow.app)")
                .build()
            chain.proceed(request)
        }
        .build()

    suspend fun searchSafeStockMedia(query: String): List<StockMediaItem> = coroutineScope {
        val cleanQuery = query.trim().ifBlank { "nature cinematic sky" }
        val archiveDeferred = async(Dispatchers.IO) { searchInternetArchive(cleanQuery) }
        val nasaDeferred = async(Dispatchers.IO) { searchNasaVideos(cleanQuery) }
        val wikimediaDeferred = async(Dispatchers.IO) { searchWikimediaImages(cleanQuery) }

        val results = listOf(archiveDeferred, nasaDeferred, wikimediaDeferred).awaitAll().flatten()
        results.distinctBy { it.mediaUrl }
    }

    private fun getJsonString(url: String): String? {
        return try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Request failed for $url: ${e.message}")
            null
        }
    }

    private fun searchInternetArchive(query: String): List<StockMediaItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val searchUrl =
            "https://archive.org/advancedsearch.php?q=($encoded)+AND+mediatype:(movies)+AND+format:(MPEG4)&fl[]=identifier,title&rows=6&output=json"
        val body = getJsonString(searchUrl) ?: return emptyList()
        return try {
            val docs = JSONObject(body)
                .optJSONObject("response")
                ?.optJSONArray("docs") ?: return emptyList()
            val items = mutableListOf<StockMediaItem>()
            for (i in 0 until minOf(docs.length(), 4)) {
                val doc = docs.optJSONObject(i) ?: continue
                val identifier = doc.optString("identifier")
                if (identifier.isBlank()) continue
                val title = doc.optString("title", identifier)
                val mp4Info = fetchArchiveMp4Info(identifier) ?: continue
                items.add(
                    StockMediaItem(
                        id = "ia_$identifier",
                        title = title,
                        sourceName = "Internet Archive",
                        mediaType = StockMediaType.VIDEO,
                        mediaUrl = mp4Info.first,
                        thumbnailUrl = "https://archive.org/services/img/$identifier",
                        width = mp4Info.second,
                        height = mp4Info.third,
                        durationSeconds = 12,
                        licenseLabel = "Public Domain / Open",
                        qualityScore = 0,
                        qualityBadge = "MP4 Video"
                    )
                )
            }
            items
        } catch (e: Exception) {
            Log.w(TAG, "Archive parse error: ${e.message}")
            emptyList()
        }
    }

    private fun fetchArchiveMp4Info(identifier: String): Triple<String, Int, Int>? {
        val metaBody = getJsonString("https://archive.org/metadata/$identifier/files") ?: return null
        return try {
            val files = JSONObject(metaBody).optJSONArray("result") ?: return null
            var bestName: String? = null
            var bestWidth = 1280
            var bestHeight = 720
            var bestSize = Long.MAX_VALUE

            for (i in 0 until files.length()) {
                val f = files.optJSONObject(i) ?: continue
                val name = f.optString("name")
                if (!name.endsWith(".mp4", ignoreCase = true)) continue
                val size = f.optString("size").toLongOrNull() ?: 0L
                // Pick lightweight MP4 (between 150KB and 28MB) for fast mobile rendering
                if (size in 150_000L..28_000_000L) {
                    val w = f.optString("width").toIntOrNull() ?: 1280
                    val h = f.optString("height").toIntOrNull() ?: 720
                    if (bestName == null || (w >= 640 && size < bestSize)) {
                        bestName = name
                        bestWidth = w
                        bestHeight = h
                        bestSize = size
                    }
                }
            }
            if (bestName == null) return null
            val encodedFile = URLEncoder.encode(bestName, "UTF-8").replace("+", "%20")
            Triple("https://archive.org/download/$identifier/$encodedFile", bestWidth, bestHeight)
        } catch (e: Exception) {
            null
        }
    }

    private fun searchNasaVideos(query: String): List<StockMediaItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://images-api.nasa.gov/search?q=$encoded&media_type=video"
        val body = getJsonString(url) ?: return emptyList()
        return try {
            val itemsArray = JSONObject(body)
                .optJSONObject("collection")
                ?.optJSONArray("items") ?: return emptyList()
            val results = mutableListOf<StockMediaItem>()
            for (i in 0 until minOf(itemsArray.length(), 4)) {
                val obj = itemsArray.optJSONObject(i) ?: continue
                val dataObj = obj.optJSONArray("data")?.optJSONObject(0) ?: continue
                val nasaId = dataObj.optString("nasa_id")
                val title = dataObj.optString("title", nasaId)
                val thumbUrl = obj.optJSONArray("links")
                    ?.optJSONObject(0)
                    ?.optString("href")
                    .orEmpty()
                val manifestUrl = obj.optString("href")
                if (manifestUrl.isBlank()) continue
                val mp4Url = resolveNasaMp4(manifestUrl) ?: continue
                results.add(
                    StockMediaItem(
                        id = "nasa_$nasaId",
                        title = title,
                        sourceName = "NASA Library",
                        mediaType = StockMediaType.VIDEO,
                        mediaUrl = mp4Url,
                        thumbnailUrl = thumbUrl.ifBlank { mp4Url },
                        width = 1280,
                        height = 720,
                        durationSeconds = 15,
                        licenseLabel = "Public Domain (NASA)",
                        qualityScore = 0,
                        qualityBadge = "HD MP4"
                    )
                )
            }
            results
        } catch (e: Exception) {
            Log.w(TAG, "NASA parse error: ${e.message}")
            emptyList()
        }
    }

    private fun resolveNasaMp4(manifestUrl: String): String? {
        val safeManifest = manifestUrl.replace("http://", "https://")
        val body = getJsonString(safeManifest) ?: return null
        return try {
            val arr = JSONArray(body)
            var mediumMp4: String? = null
            var smallMp4: String? = null
            var anyMp4: String? = null
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).replace("http://", "https://")
                if (item.endsWith(".mp4", ignoreCase = true)) {
                    when {
                        item.contains("~medium.mp4", ignoreCase = true) -> mediumMp4 = item
                        item.contains("~small.mp4", ignoreCase = true) -> smallMp4 = item
                        item.contains("~mobile.mp4", ignoreCase = true) -> if (smallMp4 == null) smallMp4 = item
                        else -> if (anyMp4 == null) anyMp4 = item
                    }
                }
            }
            mediumMp4 ?: smallMp4 ?: anyMp4
        } catch (e: Exception) {
            null
        }
    }

    private fun searchWikimediaImages(query: String): List<StockMediaItem> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url =
            "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrnamespace=6&gsrsearch=$encoded&gsrlimit=8&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=1080&format=json"
        val body = getJsonString(url) ?: return emptyList()
        return try {
            val pages = JSONObject(body)
                .optJSONObject("query")
                ?.optJSONObject("pages") ?: return emptyList()
            val items = mutableListOf<StockMediaItem>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val page = pages.optJSONObject(key) ?: continue
                val title = page.optString("title")
                    .removePrefix("File:")
                    .substringBeforeLast('.')
                    .replace('_', ' ')
                val info = page.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                val mime = info.optString("mime")
                if (mime != "image/jpeg" && mime != "image/png") continue
                val width = info.optInt("thumbwidth", info.optInt("width", 0))
                val height = info.optInt("thumbheight", info.optInt("height", 0))
                val mediaUrl = info.optString("thumburl").ifBlank { info.optString("url") }
                if (!mediaUrl.startsWith("https://") || width < 480) continue
                items.add(
                    StockMediaItem(
                        id = "wiki_$key",
                        title = title,
                        sourceName = "Wikimedia Commons",
                        mediaType = StockMediaType.IMAGE,
                        mediaUrl = mediaUrl,
                        thumbnailUrl = mediaUrl,
                        width = width,
                        height = height,
                        durationSeconds = 6,
                        licenseLabel = "CC / Public Domain",
                        qualityScore = 0,
                        qualityBadge = "Motion Slide"
                    )
                )
            }
            items
        } catch (e: Exception) {
            Log.w(TAG, "Wikimedia parse error: ${e.message}")
            emptyList()
        }
    }

    suspend fun downloadFile(url: String, destinationFile: java.io.File): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext false
                val body = response.body ?: return@withContext false
                destinationFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    destinationFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
            }
            destinationFile.exists() && destinationFile.length() > 1024L
        } catch (e: Exception) {
            Log.e(TAG, "Failed downloading $url", e)
            false
        }
    }
}
