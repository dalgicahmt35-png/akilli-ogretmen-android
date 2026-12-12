package com.ahmet.akilliogretmen

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HomeworkHomeScreen()
                }
            }
        }
    }
}

@Composable
private fun HomeworkHomeScreen() {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("akilli_ogretmen", Context.MODE_PRIVATE) }
    var homeworkUri by remember { mutableStateOf<Uri?>(null) }
    var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var studentQuestion by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableStateOf("5. sınıf") }
    var selectedSubject by remember { mutableStateOf("Matematik") }
    var selectedMode by remember { mutableStateOf("Adım adım öğren") }
    var gradeMenuExpanded by remember { mutableStateOf(false) }
    var settingsExpanded by remember { mutableStateOf(false) }
    var serverUrl by remember { mutableStateOf(preferences.getString("server_url", "") ?: "") }
    var accessToken by remember { mutableStateOf(preferences.getString("access_token", "") ?: "") }
    var accessToken by remember { mutableStateOf(preferences.getString("access_token", "") ?: "") }
    var statusMessage by remember { mutableStateOf("Ödevinin fotoğrafını çek veya galeriden seç.") }
    var analysisResult by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        homeworkUri = uri
        capturedPhoto = null
        analysisResult = ""
        statusMessage = if (uri != null) "Fotoğraf eklendi. Bilgilerini tamamlayabilirsin." else "Fotoğraf seçilmedi."
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        capturedPhoto = bitmap
        homeworkUri = null
        analysisResult = ""
        statusMessage = if (bitmap != null) "Fotoğraf çekildi. Bilgilerini tamamlayabilirsin." else "Fotoğraf çekimi iptal edildi."
    }

    val hasPhoto = homeworkUri != null || capturedPhoto != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Akıllı Öğretmen", style = MaterialTheme.typography.headlineLarge)
        Text("Ezberletmek yerine anlamana yardım eden kişisel ders yardımcın.")

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1. Ödevini ekle", style = MaterialTheme.typography.titleLarge)
                if (capturedPhoto != null) {
                    Image(
                        bitmap = capturedPhoto!!.asImageBitmap(),
                        contentDescription = "Çekilen ödev fotoğrafı",
                        modifier = Modifier.fillMaxWidth().height(230.dp),
                        contentScale = ContentScale.Fit
                    )
                } else if (homeworkUri != null) {
                    AndroidView(
                        factory = { ctx ->
                            ImageView(ctx).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                adjustViewBounds = true
                                contentDescription = "Seçilen ödev fotoğrafı"
                            }
                        },
                        update = { it.setImageURI(homeworkUri) },
                        modifier = Modifier.fillMaxWidth().height(230.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("Henüz fotoğraf eklenmedi.") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { cameraLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                        Text("Fotoğraf çek")
                    }
                    OutlinedButton(onClick = { photoPicker.launch("image/*") }, modifier = Modifier.weight(1f)) {
                        Text("Galeriden seç")
                    }
                }
                if (hasPhoto) {
                    OutlinedButton(
                        onClick = {
                            homeworkUri = null
                            capturedPhoto = null
                            analysisResult = ""
                            statusMessage = "Fotoğraf kaldırıldı."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Fotoğrafı kaldır") }
                }
            }
        }

        Text("2. Sınıfını ve dersini seç", style = MaterialTheme.typography.titleLarge)
        Box {
            OutlinedButton(onClick = { gradeMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Seviye: $selectedGrade  ▾")
            }
            DropdownMenu(expanded = gradeMenuExpanded, onDismissRequest = { gradeMenuExpanded = false }) {
                (1..12).forEach { grade ->
                    DropdownMenuItem(
                        text = { Text("$grade. sınıf") },
                        onClick = {
                            selectedGrade = "$grade. sınıf"
                            gradeMenuExpanded = false
                        }
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Matematik", "Türkçe", "Fen").forEach { subject ->
                FilterChip(selected = selectedSubject == subject, onClick = { selectedSubject = subject }, label = { Text(subject) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("İngilizce", "Sosyal", "Diğer").forEach { subject ->
                FilterChip(selected = selectedSubject == subject, onClick = { selectedSubject = subject }, label = { Text(subject) })
            }
        }

        Text("3. Nasıl çalışmak istiyorsun?", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Adım adım öğren", "Konuyu açıkla", "Benzer soru çöz").forEach { mode ->
                FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(mode) })
            }
        }

        OutlinedTextField(
            value = studentQuestion,
            onValueChange = { studentQuestion = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Takıldığın yeri yaz (isteğe bağlı)") },
            placeholder = { Text("Örneğin: Kesirleri toplarken zorlanıyorum.") },
            minLines = 3
        )

        OutlinedButton(
            onClick = { settingsExpanded = !settingsExpanded },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (settingsExpanded) "Sunucu ayarlarını gizle" else "Yapay zekâ bağlantı ayarları") }

        if (settingsExpanded) {
            OutlinedTextField(
                value = serverUrl,
                onValueChange = {
                    serverUrl = it
                    preferences.edit().putString("server_url", it.trim()).apply()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Güvenli sunucu adresi (HTTPS)") },
                placeholder = { Text("https://ornek.workers.dev/analyze") },
                singleLine = true
            )
            OutlinedTextField(
                value = accessToken,
                onValueChange = {
                    accessToken = it
                    preferences.edit().putString("access_token", it).apply()
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Uygulama erişim kodu") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true
            )
            Text(
                "Bu adres, güvenli yapay zekâ sunucusu kurulduktan sonra girilir. Gizli API anahtarı bu uygulamaya yazılmaz.",
                style = MaterialTheme.typography.bodySmall
            )
        }

        Button(
            enabled = !isAnalyzing,
            onClick = {
                if (!hasPhoto && studentQuestion.isBlank()) {
                    statusMessage = "Devam etmek için fotoğraf ekle veya sorunu yaz."
                } else if (serverUrl.isBlank() || accessToken.isBlank()) {
                    settingsExpanded = true
                    statusMessage = "Yapay zekâ bağlantısı için sunucu adresi ve erişim kodu girilmeli."
                } else {
                    isAnalyzing = true
                    analysisResult = ""
                    statusMessage = "Ödevin güvenli sunucuya gönderiliyor..."
                    analyzeHomework(
                        context = context,
                        imageUri = homeworkUri,
                        bitmap = capturedPhoto,
                        endpoint = serverUrl.trim(),
                        accessToken = accessToken.trim(),
                        grade = selectedGrade,
                        subject = selectedSubject,
                        question = studentQuestion,
                        mode = selectedMode
                    ) { result, error ->
                        isAnalyzing = false
                        if (error == null) {
                            analysisResult = result
                            statusMessage = "İnceleme tamamlandı."
                        } else {
                            statusMessage = error
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isAnalyzing) "İnceleniyor..." else "Öğrenmeye başla")
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Durum", style = MaterialTheme.typography.titleMedium)
                Text(statusMessage)
            }
        }

        if (analysisResult.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Öğretmenin açıklaması", style = MaterialTheme.typography.titleLarge)
                    Text(analysisResult)
                }
            }
        }

        Text("Öğretmen; cevabı hemen vermek yerine konuyu açıklar, ipuçları sunar ve öğrencinin kendi çözümünü bulmasına yardım eder.")
        Text("Fotoğraf veya soru, yalnızca sen Öğrenmeye başla düğmesine bastığında belirttiğin sunucuya gönderilir. API anahtarı uygulamada saklanmaz.", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Sürüm 0.4.0", style = MaterialTheme.typography.labelMedium)
    }
}

private fun analyzeHomework(
    context: Context,
    imageUri: Uri?,
    bitmap: Bitmap?,
    endpoint: String,
    accessToken: String,
    grade: String,
    subject: String,
    question: String,
    mode: String,
    onComplete: (String, String?) -> Unit
) {
    Thread {
        var connection: HttpURLConnection? = null
        try {
            val photo = bitmap ?: imageUri?.let { uri ->
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
            val payload = JSONObject()
                .put("grade", grade)
                .put("subject", subject)
                .put("question", question)
                .put("mode", mode)

            if (photo != null) {
                val maxSide = 1600
                val scale = minOf(1f, maxSide.toFloat() / maxOf(photo.width, photo.height))
                val resized = if (scale < 1f) {
                    Bitmap.createScaledBitmap(photo, (photo.width * scale).toInt(), (photo.height * scale).toInt(), true)
                } else photo
                val output = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, 82, output)
                payload.put("imageBase64", Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP))
                payload.put("mimeType", "image/jpeg")
                if (resized !== photo) resized.recycle()
            }

            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20000
                readTimeout = 90000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("X-App-Token", accessToken)
            }
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val responseText = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Sunucu hatası ($code): ${responseText.take(300)}")
            }
            val response = JSONObject(responseText)
            val answer = response.optString("answer")
            if (answer.isBlank()) throw IllegalStateException("Sunucudan açıklama alınamadı.")
            Handler(Looper.getMainLooper()).post { onComplete(answer, null) }
        } catch (e: Exception) {
            val message = when (e) {
                is java.net.UnknownHostException -> "Sunucu bulunamadı. İnternet bağlantısını ve sunucu adresini kontrol et."
                is java.net.SocketTimeoutException -> "Sunucu yanıt vermekte gecikti. Biraz sonra tekrar dene."
                else -> e.message ?: "Beklenmeyen bir bağlantı hatası oluştu."
            }
            Handler(Looper.getMainLooper()).post { onComplete("", message) }
        } finally {
            connection?.disconnect()
        }
    }.start()
}
