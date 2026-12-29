package com.rupeeledger.app.kharcha.backup

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant

/**
 * One file, `kharcha_backup.json`, in the Drive appDataFolder (hidden, private to this app).
 * Plain Drive v3 REST calls — no extra SDK.
 */
object DriveBackup {

    private const val FILE_NAME = "kharcha_backup.json"
    private const val API = "https://www.googleapis.com"

    data class RemoteFile(val id: String, val modifiedAtMillis: Long)

    class HttpError(val code: Int, message: String) : IOException(message)

    suspend fun find(token: String): RemoteFile? = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode("name = '$FILE_NAME'", "UTF-8")
        val body = call(token, "GET", "$API/drive/v3/files?spaces=appDataFolder&q=$q&fields=files(id,modifiedTime)&orderBy=modifiedTime%20desc")
        val files = JSONObject(body).optJSONArray("files") ?: return@withContext null
        if (files.length() == 0) return@withContext null
        val f = files.getJSONObject(0)
        RemoteFile(
            id = f.getString("id"),
            modifiedAtMillis = runCatching { Instant.parse(f.getString("modifiedTime")).toEpochMilli() }.getOrDefault(0L)
        )
    }

    suspend fun download(token: String, fileId: String): String = withContext(Dispatchers.IO) {
        call(token, "GET", "$API/drive/v3/files/$fileId?alt=media")
    }

    /** Creates the file the first time, then overwrites it. */
    suspend fun upload(token: String, json: String) = withContext(Dispatchers.IO) {
        val existing = find(token)
        if (existing == null) {
            val boundary = "kharcha${System.nanoTime()}"
            val meta = JSONObject().put("name", FILE_NAME).put("parents", org.json.JSONArray().put("appDataFolder"))
            val multipart = buildString {
                append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                append(meta.toString()).append("\r\n")
                append("--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n")
                append(json).append("\r\n--$boundary--")
            }
            call(token, "POST", "$API/upload/drive/v3/files?uploadType=multipart", multipart, "multipart/related; boundary=$boundary")
        } else {
            // HttpURLConnection has no PATCH; Google accepts POST + method override.
            call(token, "POST", "$API/upload/drive/v3/files/${existing.id}?uploadType=media", json, "application/json; charset=UTF-8", override = "PATCH")
        }
        Unit
    }

    private fun call(
        token: String,
        method: String,
        url: String,
        body: String? = null,
        contentType: String? = null,
        override: String? = null
    ): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 60_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            override?.let { conn.setRequestProperty("X-HTTP-Method-Override", it) }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", contentType)
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw HttpError(code, "Drive $method failed ($code) ${err.take(200)}")
            }
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
