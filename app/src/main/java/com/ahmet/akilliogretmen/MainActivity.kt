package com.ahmet.akilliogretmen

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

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
    var homeworkUri by remember { mutableStateOf<Uri?>(null) }
    var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var studentQuestion by remember { mutableStateOf("") }
    var selectedGrade by remember { mutableStateOf("5. sınıf") }
    var selectedSubject by remember { mutableStateOf("Matematik") }
    var selectedMode by remember { mutableStateOf("Adım adım öğren") }
    var gradeMenuExpanded by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Ödevinin fotoğrafını çek veya galeriden seç.") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        homeworkUri = uri
        capturedPhoto = null
        statusMessage = if (uri != null) "Fotoğraf eklendi. Bilgilerini tamamlayabilirsin." else "Fotoğraf seçilmedi."
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        capturedPhoto = bitmap
        homeworkUri = null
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
                        factory = { context ->
                            ImageView(context).apply {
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
                    ) {
                        Text("Henüz fotoğraf eklenmedi.")
                    }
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
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    label = { Text(subject) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("İngilizce", "Sosyal", "Diğer").forEach { subject ->
                FilterChip(
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    label = { Text(subject) }
                )
            }
        }

        Text("3. Nasıl çalışmak istiyorsun?", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Adım adım öğren", "Konuyu açıkla", "Benzer soru çöz").forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { selectedMode = mode },
                    label = { Text(mode) }
                )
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

        Button(
            onClick = {
                statusMessage = when {
                    !hasPhoto && studentQuestion.isBlank() -> "Devam etmek için fotoğraf ekle veya sorunu yaz."
                    else -> "Bilgilerin hazır: $selectedGrade • $selectedSubject • $selectedMode. Yapay zekâ sunucusu henüz bağlanmadığı için analiz başlatılamıyor."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Öğrenmeye başla")
        }

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Durum", style = MaterialTheme.typography.titleMedium)
                Text(statusMessage)
            }
        }

        Text("Akıllı Öğretmen cevapları doğrudan vermek yerine önce konuyu açıklar, küçük ipuçları sunar ve öğrencinin kendi çözümünü bulmasına yardım eder.")
        Text("Gizlilik: Ödev fotoğrafları uygulama içinde otomatik olarak paylaşılmaz. Yapay zekâ bağlantısı açıldığında gönderimden önce öğrenciye bilgi verilecektir.", style = MaterialTheme.typography.bodySmall)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Sürüm 0.3.0", style = MaterialTheme.typography.labelMedium)
    }
}
