package com.dalgicahmt.ozelders

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ApiResult(val ok: Boolean, val message: String, val role: String? = null, val data: String? = null)

object ApiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .callTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile private var accessToken: String? = null
    private val baseUrl: String get() = BuildConfig.API_BASE_URL.trimEnd('/') + "/"

    fun clearSession() { accessToken = null }

    suspend fun login(email: String, password: String): ApiResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().put("email", email.trim()).put("password", password)
            val request = Request.Builder()
                .url(baseUrl + "api/v1/auth/login")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val data = runCatching { JSONObject(raw) }.getOrNull()
                if (!response.isSuccessful || data == null) {
                    ApiResult(false, data?.optString("error")?.takeIf { it.isNotBlank() }
                        ?: "Sunucuya bağlanılamadı (${response.code}).")
                } else {
                    val token = data.optString("token")
                    val role = data.optJSONObject("user")?.optString("role")
                    if (token.isBlank() || role.isNullOrBlank()) {
                        ApiResult(false, "Sunucu yanıtı eksik.")
                    } else {
                        accessToken = token
                        ApiResult(true, "Giriş başarılı.", role)
                    }
                }
            }
        } catch (e: Exception) {
            ApiResult(false, "Bağlantı kurulamadı. İnternet ve sunucu adresini kontrol edin.")
        }
    }

    suspend fun registerTeacher(name: String, email: String, password: String): ApiResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().put("display_name", name.trim())
                .put("email", email.trim()).put("password", password)
            val request = Request.Builder().url(baseUrl + "api/v1/auth/register")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                val data = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                if (!response.isSuccessful || data == null) {
                    ApiResult(false, data?.optString("error")?.takeIf { it.isNotBlank() } ?: "Kayıt tamamlanamadı.")
                } else {
                    accessToken = data.optString("token")
                    ApiResult(accessToken?.isNotBlank() == true, "Öğretmen hesabı oluşturuldu.", "teacher")
                }
            }
        } catch (e: Exception) {
            ApiResult(false, "Sunucuya bağlanılamadı. Sunucu adresini kontrol edin.")
        }
    }

    suspend fun createStudent(name: String, email: String, grade: Int, year: String, temporaryPassword: String): ApiResult = withContext(Dispatchers.IO) {
        try {
            val token = accessToken ?: return@withContext ApiResult(false, "Önce öğretmen girişi yapın.")
            val payload = JSONObject().put("display_name", name.trim()).put("email", email.trim())
                .put("grade_level", grade).put("academic_year", year.trim())
                .put("temporary_password", temporaryPassword)
            val request = Request.Builder().url(baseUrl + "api/v1/students")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                val data = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                if (!response.isSuccessful || data == null) {
                    ApiResult(false, data?.optString("error")?.takeIf { it.isNotBlank() } ?: "Öğrenci kaydedilemedi.")
                } else ApiResult(true, "Öğrenci hesabı oluşturuldu.", data = data.optString("id"))
            }
        } catch (e: Exception) { ApiResult(false, "Sunucuya bağlanılamadı.") }
    }

    suspend fun createGuardian(studentId: String, name: String, email: String, temporaryPassword: String, relationship: String): ApiResult = withContext(Dispatchers.IO) {
        try {
            val token = accessToken ?: return@withContext ApiResult(false, "Önce öğretmen girişi yapın.")
            val payload = JSONObject().put("display_name", name.trim()).put("email", email.trim())
                .put("temporary_password", temporaryPassword).put("relationship", relationship)
            val request = Request.Builder().url(baseUrl + "api/v1/students/$studentId/guardians")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                val data = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                if (!response.isSuccessful || data == null) ApiResult(false, data?.optString("error") ?: "Veli hesabı oluşturulamadı.")
                else ApiResult(true, "Veli hesabı oluşturuldu. Veli onayı bekleniyor.")
            }
        } catch (e: Exception) { ApiResult(false, "Sunucuya bağlanılamadı.") }
    }

    suspend fun updateGuardianConsent(studentId: String, granted: Boolean): ApiResult = withContext(Dispatchers.IO) {
        try {
            val token = accessToken ?: return@withContext ApiResult(false, "Önce veli girişi yapın.")
            val payload = JSONObject().put("student_id", studentId).put("granted", granted).put("policy_version", "v1")
            val request = Request.Builder().url(baseUrl + "api/v1/guardian/consent")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())).build()
            client.newCall(request).execute().use { response ->
                val data = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                if (!response.isSuccessful || data == null) ApiResult(false, data?.optString("error") ?: "Onay kaydedilemedi.")
                else ApiResult(true, if (granted) "Veli onayı kaydedildi." else "Erişim onayı geri çekildi.")
            }
        } catch (e: Exception) { ApiResult(false, "Sunucuya bağlanılamadı.") }
    }

    suspend fun get(path: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val token = accessToken ?: error("Oturum açılmamış.")
            val request = Request.Builder().url(baseUrl + path.trimStart('/'))
                .header("Authorization", "Bearer $token").get().build()
            client.newCall(request).execute().use { response ->
                val text = response.body?.string().orEmpty()
                if (!response.isSuccessful) error("İstek başarısız (${response.code}).")
                text
            }
        }
    }
}
