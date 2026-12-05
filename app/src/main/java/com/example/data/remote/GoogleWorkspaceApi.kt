package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class DriveSpreadsheetFile(
    val id: String,
    val name: String,
    val webViewLink: String = "",
    val modifiedTime: String = ""
)

@Serializable
data class CreatedSpreadsheetInfo(
    val spreadsheetId: String,
    val spreadsheetUrl: String,
    val title: String,
    val sheetIds: Map<String, Int> = emptyMap()
)

class GoogleWorkspaceApi {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun fetchUserEmail(accessToken: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("https://www.googleapis.com/oauth2/v3/userinfo")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val obj = json.parseToJsonElement(body).jsonObject
                obj["email"]?.jsonPrimitive?.content
            }
        }.getOrNull()
    }

    suspend fun createSpreadsheetWithTabs(
        accessToken: String,
        title: String,
        tabNames: List<String>
    ): Result<CreatedSpreadsheetInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                putJsonObject("properties") {
                    put("title", title)
                    put("locale", "id_ID")
                }
                putJsonArray("sheets") {
                    tabNames.forEachIndexed { idx, tab ->
                        add(buildJsonObject {
                            putJsonObject("properties") {
                                put("title", tab)
                                put("index", idx)
                                putJsonObject("gridProperties") {
                                    put("frozenRowCount", 1)
                                }
                            }
                        })
                    }
                }
            }
            val req = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Gagal membuat Google Spreadsheet (${resp.code}): $body")
                }
                val root = json.parseToJsonElement(body).jsonObject
                val id = root["spreadsheetId"]?.jsonPrimitive?.content ?: error("spreadsheetId kosong")
                val url = root["spreadsheetUrl"]?.jsonPrimitive?.content ?: "https://docs.google.com/spreadsheets/d/$id"
                val sheetIds = mutableMapOf<String, Int>()
                root["sheets"]?.jsonArray?.forEach { elem ->
                    val props = elem.jsonObject["properties"]?.jsonObject
                    val t = props?.get("title")?.jsonPrimitive?.content
                    val sid = props?.get("sheetId")?.jsonPrimitive?.content?.toIntOrNull()
                    if (t != null && sid != null) sheetIds[t] = sid
                }
                CreatedSpreadsheetInfo(id, url, title, sheetIds)
            }
        }
    }

    suspend fun styleHeaderRows(
        accessToken: String,
        spreadsheetId: String,
        sheetIds: Map<String, Int>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (sheetIds.isEmpty()) return@runCatching
            val requests = buildJsonArray {
                sheetIds.values.forEach { sheetId ->
                    add(buildJsonObject {
                        putJsonObject("repeatCell") {
                            putJsonObject("range") {
                                put("sheetId", sheetId)
                                put("startRowIndex", 0)
                                put("endRowIndex", 1)
                            }
                            putJsonObject("cell") {
                                putJsonObject("userEnteredFormat") {
                                    putJsonObject("backgroundColor") {
                                        put("red", 0.043f)
                                        put("green", 0.431f)
                                        put("blue", 0.310f)
                                    }
                                    putJsonObject("textFormat") {
                                        put("bold", true)
                                        putJsonObject("foregroundColor") {
                                            put("red", 1f)
                                            put("green", 1f)
                                            put("blue", 1f)
                                        }
                                    }
                                }
                            }
                            put("fields", "userEnteredFormat(backgroundColor,textFormat)")
                        }
                    })
                    add(buildJsonObject {
                        putJsonObject("autoResizeDimensions") {
                            putJsonObject("dimensions") {
                                put("sheetId", sheetId)
                                put("dimension", "COLUMNS")
                                put("startIndex", 0)
                                put("endIndex", 18)
                            }
                        }
                    })
                }
            }
            val payload = buildJsonObject { put("requests", requests) }
            val req = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId:batchUpdate")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    error("Gagal memformat header sheet (${resp.code}): $body")
                }
            }
        }
    }

    suspend fun clearAndWriteSheet(
        accessToken: String,
        spreadsheetId: String,
        sheetName: String,
        rows: List<List<String>>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedRange = URLEncoder.encode("$sheetName!A:Z", "UTF-8")
            val clearReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$encodedRange:clear")
                .addHeader("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(clearReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    error("Gagal clear sheet $sheetName (${resp.code}): $err")
                }
            }

            val writeRange = URLEncoder.encode("$sheetName!A1", "UTF-8")
            val bodyJson = buildJsonObject {
                put("range", "$sheetName!A1")
                put("majorDimension", "ROWS")
                putJsonArray("values") {
                    rows.forEach { row ->
                        add(buildJsonArray {
                            row.forEach { cell -> add(JsonPrimitive(cell)) }
                        })
                    }
                }
            }
            val writeReq = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$writeRange?valueInputOption=USER_ENTERED")
                .addHeader("Authorization", "Bearer $accessToken")
                .put(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(writeReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val err = resp.body?.string().orEmpty()
                    error("Gagal menulis sheet $sheetName (${resp.code}): $err")
                }
            }
        }
    }

    suspend fun readSheetRows(
        accessToken: String,
        spreadsheetId: String,
        sheetName: String
    ): Result<List<List<String>>> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedRange = URLEncoder.encode("$sheetName!A:Z", "UTF-8")
            val req = Request.Builder()
                .url("https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/$encodedRange")
                .addHeader("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error("Gagal membaca sheet $sheetName (${resp.code}): $body")
                }
                val obj = json.parseToJsonElement(body).jsonObject
                val values: JsonArray = obj["values"]?.jsonArray ?: return@use emptyList()
                values.map { rowElem ->
                    rowElem.jsonArray.map { cell -> cell.jsonPrimitive.content }
                }
            }
        }
    }

    suspend fun listSpreadsheetsInDrive(accessToken: String): Result<List<DriveSpreadsheetFile>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = URLEncoder.encode(
                    "mimeType='application/vnd.google-apps.spreadsheet' and trashed=false",
                    "UTF-8"
                )
                val fields = URLEncoder.encode("files(id,name,webViewLink,modifiedTime)", "UTF-8")
                val req = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$query&fields=$fields&orderBy=modifiedTime desc&pageSize=25")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("Gagal membaca Google Drive (${resp.code}): $body")
                    }
                    val obj = json.parseToJsonElement(body).jsonObject
                    val files = obj["files"]?.jsonArray ?: return@use emptyList()
                    files.map { elem ->
                        val item = elem.jsonObject
                        DriveSpreadsheetFile(
                            id = item["id"]?.jsonPrimitive?.content.orEmpty(),
                            name = item["name"]?.jsonPrimitive?.content.orEmpty(),
                            webViewLink = item["webViewLink"]?.jsonPrimitive?.content.orEmpty(),
                            modifiedTime = item["modifiedTime"]?.jsonPrimitive?.content.orEmpty()
                        )
                    }
                }
            }
        }

    suspend fun ensureDriveFolder(accessToken: String, folderName: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val q = URLEncoder.encode(
                    "mimeType='application/vnd.google-apps.folder' and name='$folderName' and trashed=false",
                    "UTF-8"
                )
                val findReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files?q=$q&fields=files(id,name)")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(findReq).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val body = resp.body?.string().orEmpty()
                        val files = json.parseToJsonElement(body).jsonObject["files"]?.jsonArray
                        val existingId = files?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.content
                        if (!existingId.isNullOrBlank()) return@runCatching existingId
                    }
                }

                val meta = buildJsonObject {
                    put("name", folderName)
                    put("mimeType", "application/vnd.google-apps.folder")
                }
                val createReq = Request.Builder()
                    .url("https://www.googleapis.com/drive/v3/files")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .post(meta.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(createReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Gagal membuat folder Drive (${resp.code}): $body")
                    json.parseToJsonElement(body).jsonObject["id"]?.jsonPrimitive?.content
                        ?: error("Folder ID kosong")
                }
            }
        }

    suspend fun uploadPdfToDrive(
        accessToken: String,
        pdfFile: File,
        folderId: String?
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val metadataJson = buildJsonObject {
                put("name", pdfFile.name)
                if (!folderId.isNullOrBlank()) {
                    putJsonArray("parents") { add(JsonPrimitive(folderId)) }
                }
            }
            val multipart = MultipartBody.Builder()
                .setType("multipart/related".toMediaType())
                .addPart(
                    json.encodeToString(JsonObject.serializer(), metadataJson)
                        .toRequestBody("application/json; charset=utf-8".toMediaType())
                )
                .addPart(
                    pdfFile.asRequestBody("application/pdf".toMediaType())
                )
                .build()

            val req = Request.Builder()
                .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,webViewLink")
                .addHeader("Authorization", "Bearer $accessToken")
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("Gagal unggah PDF ke Drive (${resp.code}): $body")
                val obj = json.parseToJsonElement(body).jsonObject
                obj["webViewLink"]?.jsonPrimitive?.content
                    ?: obj["id"]?.jsonPrimitive?.content
                    ?: "Berhasil diunggah"
            }
        }
    }
}
