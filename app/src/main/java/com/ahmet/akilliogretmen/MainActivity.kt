package com.ahmet.akilliogretmen

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
    var studentQuestion by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("Başlamak için ödevinin fotoğrafını seç.") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        homeworkUri = uri
        statusMessage = if (uri != null) {
            "Fotoğraf eklendi. Şimdi soruyla ilgili takıldığın yeri yazabilirsin."
        } else {
            "Fotoğraf seçilmedi."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Akıllı Öğretmen",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Ödevini birlikte anlayalım. Fotoğrafını ekle, takıldığın yeri anlat."
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (homeworkUri == null) {
                        "Ödev fotoğrafın burada görünecek."
                    } else {
                        "Seçtiğin ödev fotoğrafı"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                if (homeworkUri != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AndroidView(
                        factory = { context ->
                            ImageView(context).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                adjustViewBounds = true
                                contentDescription = "Seçilen ödev fotoğrafı"
                            }
                        },
                        update = { imageView ->
                            imageView.setImageURI(homeworkUri)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            homeworkUri = null
                            statusMessage = "Fotoğraf kaldırıldı. Yeni bir fotoğraf seçebilirsin."
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fotoğrafı kaldır")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (homeworkUri == null) "Ödev fotoğrafı seç" else "Başka fotoğraf seç")
                }
            }
        }

        OutlinedTextField(
            value = studentQuestion,
            onValueChange = { studentQuestion = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Hangi konuda yardıma ihtiyacın var?") },
            placeholder = { Text("Örneğin: Bu matematik sorusunu anlamadım.") },
            minLines = 3
        )

        Button(
            onClick = {
                statusMessage = when {
                    homeworkUri == null -> "Önce ödev fotoğrafını seçmelisin."
                    studentQuestion.isBlank() -> "İstersen takıldığın yeri birkaç kelimeyle yazabilirsin. Yapay zekâ bağlantısı henüz kurulmadı."
                    else -> "Fotoğrafın ve notun hazır. Yapay zekâ ile çözümleme özelliği henüz etkinleştirilmedi."
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ödevimi incelemeye hazırla")
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Durum", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text(statusMessage)
            }
        }

        Text(
            text = "Öğretme yaklaşımı: Sorunun cevabını hemen vermek yerine konuyu açıklamak, öğrenciyi adım adım yönlendirmek ve benzer alıştırmalar hazırlamak."
        )

        Text(
            text = "Not: Fotoğraf seçme ve önizleme çalışır. Yapay zekâ analizi için güvenli bir sunucu bağlantısı henüz eklenmelidir.",
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "İlk geliştirme sürümü • 0.2.0",
            style = MaterialTheme.typography.labelMedium
        )
    }
}
