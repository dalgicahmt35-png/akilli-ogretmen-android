package com.ahmet.akilliogretmen

import android.net.Uri
import android.os.Bundle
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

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

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        homeworkUri = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Akıllı Öğretmen",
            style = MaterialTheme.typography.headlineLarge
        )
        Text(
            text = "Ödevini birlikte anlayalım. Fotoğrafını seç, takıldığın yeri anlat."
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
                        "Henüz ödev fotoğrafı seçilmedi."
                    } else {
                        "Ödev fotoğrafı seçildi. Hazır olduğunda inceleme adımına geçebiliriz."
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { photoPicker.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ödev fotoğrafı seç")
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

        Text(
            text = "Sonraki aşama: Fotoğrafı ve sorunu güvenli yapay zekâ servisine gönderip, cevabı doğrudan vermek yerine adım adım öğretmek."
        )

        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "İlk geliştirme sürümü • 0.1.0",
            style = MaterialTheme.typography.labelMedium
        )
    }
}
