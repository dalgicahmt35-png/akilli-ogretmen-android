package com.dalgicahmt.ozelders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private enum class UserRole(val title: String, val subtitle: String) {
    TEACHER("Öğretmen", "Öğrencileri ve eğitim sürecini yönet"),
    STUDENT("Öğrenci", "Ödevlerini ve hedeflerini takip et"),
    PARENT("Veli", "Çocuğunun gelişimini takip et")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = androidx.compose.ui.graphics.Color(0xFF2457A7),
                    secondary = androidx.compose.ui.graphics.Color(0xFF168477),
                    background = androidx.compose.ui.graphics.Color(0xFFF5F7FB)
                )
            ) { AppRoot() }
        }
    }
}

@Composable
private fun AppRoot() {
    var role by remember { mutableStateOf<UserRole?>(null) }
    var signedIn by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    if (role == null) {
        RoleSelection { role = it }
    } else if (!signedIn) {
        LoginScreen(
            role = role!!,
            email = email,
            onEmail = { email = it },
            password = password,
            onPassword = { password = it },
            onBack = { role = null },
            onContinue = { signedIn = true }
        )
    } else {
        Dashboard(role = role!!, onSignOut = {
            signedIn = false
            role = null
            password = ""
        })
    }
}

@Composable
private fun PageFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
private fun RoleSelection(onSelect: (UserRole) -> Unit) {
    PageFrame {
        Spacer(Modifier.height(30.dp))
        Text("Özel Ders Takip", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Öğretmen, öğrenci ve veli için tek eğitim platformu.")
        Spacer(Modifier.height(12.dp))
        UserRole.values().forEach { role ->
            Card(
                onClick = { onSelect(role) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(role.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(role.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Devam et  →", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("İlk arayüz prototipi • 0.1.0", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun LoginScreen(
    role: UserRole,
    email: String,
    onEmail: (String) -> Unit,
    password: String,
    onPassword: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit
) {
    PageFrame {
        Text("← Geri", color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
        Text(role.title + " girişi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Hesap bilgilerini girerek devam et.")
        OutlinedTextField(email, onEmail, modifier = Modifier.fillMaxWidth(), label = { Text("E-posta") }, singleLine = true)
        OutlinedTextField(password, onPassword, modifier = Modifier.fillMaxWidth(), label = { Text("Şifre") }, singleLine = true)
        Button(
            onClick = onContinue,
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank() && password.isNotBlank()
        ) { Text("Giriş yap (arayüz demosu)") }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Rol seçimine dön") }
        Text(
            "Bu sürümde giriş ekranı görsel prototiptir. Gerçek hesap doğrulaması ve rol yetkileri sunucu bağlantısı aşamasında eklenecektir.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun Dashboard(role: UserRole, onSignOut: () -> Unit) {
    val title = when (role) {
        UserRole.TEACHER -> "Öğretmen paneli"
        UserRole.STUDENT -> "Öğrenci paneli"
        UserRole.PARENT -> "Veli paneli"
    }
    PageFrame {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("Özel Ders Takip", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onSignOut) { Text("Çıkış") }
        }
        when (role) {
            UserRole.TEACHER -> TeacherDashboard()
            UserRole.STUDENT -> StudentDashboard()
            UserRole.PARENT -> ParentDashboard()
        }
        Text(
            "Örnek ekran verileridir. Henüz gerçek öğrenci kaydı veya sunucu bağlantısı yoktur.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricCard(label: String, value: String, detail: String) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(detail, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun TeacherDashboard() {
    val students = listOf("Elif Yılmaz • 5. sınıf", "Mert Kaya • 6. sınıf", "Zeynep Demir • 4. sınıf")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp)) {
        item { MetricCard("Aktif öğrenciler", "12", "Öğretmenin öğrenci listesi") }
        item { MetricCard("Bugün teslim bekleyen", "5", "Kontrol edilmesi gereken ödev") }
        item { Text("Öğrenciler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        items(students) { student ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(student, modifier = Modifier.weight(1f))
                    Text("Aç", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Text("Yönetim alanları", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            listOf("Ödev oluştur ve dosya yükle", "MEB müfredatı ve yıllık plan", "Haftalık konu takibi", "Günlük soru hedefleri", "Kaynak kitap ve dokümanlar", "Başarı raporları").forEach {
                Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) }
            }
        }
    }
}

@Composable
private fun StudentDashboard() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard("Bugünkü soru hedefin", "80 soru", "Şu ana kadar 52 soru tamamlandı")
        MetricCard("Ödevlerin", "3 görev", "2 tamamlandı • 1 bekliyor")
        Text("Bugünkü dersler", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        listOf("Matematik • Kesirler • 30 soru", "Türkçe • Paragraf • 25 soru", "Fen • Kuvvet • 25 soru").forEach {
            Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) }
        }
        Text("Ödev çözümünü PDF, Word veya fotoğraf olarak gönderme alanı sonraki geliştirme adımında eklenecek.")
    }
}

@Composable
private fun ParentDashboard() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MetricCard("Haftalık tamamlanan ödev", "4 / 5", "Bir ödevin teslimi bekleniyor")
        MetricCard("Bu haftaki soru sayısı", "286", "Doğru 214 • Yanlış 48 • Boş 24")
        Text("Konu ilerlemesi", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        listOf("Kesirler • Devam ediyor", "Doğal sayılar • Tamamlandı", "Paragraf • Tekrar gerekli").forEach {
            Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) }
        }
    }
}
