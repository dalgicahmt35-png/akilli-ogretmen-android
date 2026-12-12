package com.dalgicahmt.ozelders

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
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
import kotlinx.coroutines.launch
import org.json.JSONArray

private enum class UserRole(val title: String, val subtitle: String, val apiRole: String) {
    TEACHER("Öğretmen", "Öğrencileri ve tüm eğitim sürecini yönet", "teacher"),
    STUDENT("Öğrenci", "Derslerini, ödevlerini ve gelişimini takip et", "student"),
    PARENT("Veli", "Çocuğunun eğitim gelişimini takip et", "parent")
}

private data class AppModule(val title: String, val description: String, val fields: List<String>)

private val teacherModules = listOf(
    AppModule("Öğrenciler ve veliler", "Öğrenci profilleri, sınıf/branş bilgisi, veli eşleştirme ve özel notlar.", listOf("Öğrenci adı", "E-posta", "Sınıf", "Öğretim yılı", "Geçici şifre")),
    AppModule("Veli hesabı oluştur", "Mevcut öğrencinin velisini davet et; veli ilk girişte eğitim verisi erişimini onaylar.", listOf("Öğrenci ID", "Veli adı", "Veli e-posta", "Veli geçici şifresi", "Yakınlık")),
    AppModule("Ders takvimi", "Haftalık/aylık ders planı, çevrim içi veya yüz yüze ders, erteleme ve telafi.", listOf("Ders başlığı", "Öğrenci", "Tarih ve saat", "Süre (dakika)", "Ders yeri veya bağlantı")),
    AppModule("Katılım ve ders notları", "Katıldı, gelmedi, geç kaldı veya mazeretli kaydı; işlenen konular.", listOf("Öğrenci", "Ders tarihi", "Katılım durumu", "İşlenen konu", "Öğretmen notu")),
    AppModule("Ödev ve dosya gönderimi", "PDF, Word ve fotoğraf ödevi; öğrenci çözümü ve öğretmen geri bildirimi.", listOf("Ödev başlığı", "Ders/konu", "Açıklama", "Son teslim tarihi", "Öğrenci veya grup")),
    AppModule("MEB müfredatı ve yıllık plan", "Kaynağı ve öğretim yılı doğrulanmış MEB kazanımları ile özel öğretmen planı.", listOf("Sınıf", "Ders", "Ünite/konu", "Kazanım kodu", "Öğretim yılı", "Kaynak bağlantısı")),
    AppModule("Haftalık çalışma planı", "Öğrenciye özel konu, gün, süre ve soru hedefleri.", listOf("Öğrenci", "Ders", "Konu", "Planlanan gün", "Dakika hedefi", "Soru hedefi")),
    AppModule("Günlük soru hedefleri", "Doğru, yanlış, boş ve günlük hedeflerin konu bazında takibi.", listOf("Öğrenci", "Tarih", "Ders", "Konu", "Hedef", "Doğru", "Yanlış", "Boş")),
    AppModule("Sınav ve deneme sonuçları", "Sınav oluşturma, ders bazında net/puan ve gelişim geçmişi.", listOf("Sınav adı", "Öğrenci", "Sınav tarihi", "Ders", "Doğru", "Yanlış", "Boş", "Puan")),
    AppModule("Konu başarı analizi", "Konu hâkimiyeti, tekrar gereken alanlar ve gelişim yüzdesi.", listOf("Öğrenci", "Ders", "Konu", "Başarı yüzdesi", "Durum")),
    AppModule("Kaynak kütüphanesi", "Kitap, doküman, bağlantı ve konu etiketli çalışma kaynakları.", listOf("Kaynak adı", "Ders", "Konu", "Dosya veya bağlantı", "Açıklama")),
    AppModule("Yapay zekâ soru atölyesi", "Seviye ve konuya göre taslak soru üretimi. Öğretmen onayı olmadan yayınlanmaz.", listOf("Sınıf/seviye", "Ders", "Konu", "Zorluk", "Soru sayısı", "Kaynak doküman")),
    AppModule("Mesajlar ve duyurular", "Öğrenci/veli konuşmaları, dosya ekleri ve toplu duyurular.", listOf("Alıcı", "Mesaj veya duyuru başlığı", "Mesaj içeriği")),
    AppModule("Bildirim merkezi", "Ödev, teslim tarihi, ders hatırlatma, geri bildirim ve duyurular.", listOf("Bildirim türü", "Başlık", "Mesaj", "Gönderim zamanı")),
    AppModule("Gelişim raporları", "Devam, ödev, soru, sınav ve konu ilerlemesi; PDF/CSV rapor hedefi.", listOf("Öğrenci", "Başlangıç tarihi", "Bitiş tarihi", "Rapor türü")),
    AppModule("Öğretmen profili ve gizlilik", "Profil, branşlar, logo, iletişim tercihleri, veli onayı ve veri talepleri.", listOf("Görünen ad", "Branşlar", "Profil açıklaması", "İletişim telefonu", "Logo bağlantısı"))
)

private val studentModules = listOf(
    AppModule("Ders programım", "Yaklaşan dersler, ders bağlantısı ve geçmiş dersler.", listOf("Tarih aralığı")),
    AppModule("Ödevlerim ve dosya teslimi", "Ödev dosyalarını aç, çözümünü PDF/Word/fotoğraf olarak gönder.", listOf("Ödev", "Çözüm açıklaması", "Dosya seçimi")),
    AppModule("Çalışma planım", "Günlük ve haftalık konu/süre/soru hedefleri.", listOf("Tarih", "Ders", "Konu", "Çalışma dakikası", "Çözülen soru")),
    AppModule("Soru sonuçlarım", "Doğru, yanlış, boş ve hedef takibi.", listOf("Ders", "Konu", "Doğru", "Yanlış", "Boş")),
    AppModule("Sınavlarım", "Deneme sonuçları, puan ve gelişim.", listOf("Sınav adı")),
    AppModule("Kaynaklarım", "Öğretmenin paylaştığı kitap ve çalışma dosyaları.", listOf("Ders veya konu")),
    AppModule("Mesajlarım", "Öğretmenle güvenli iletişim.", listOf("Mesaj")),
    AppModule("Gelişim raporum", "Konu başarısı, ödev ve çalışma geçmişi.", listOf("Rapor dönemi"))
)

private val parentModules = listOf(
    AppModule("Veli veri erişim onayı", "Çocuğunuzun eğitim verilerinin görüntülenmesine izin verin veya verdiğiniz izni geri çekin.", listOf("Öğrenci ID", "Onay (evet/hayır)")),
    AppModule("Çocuğumun ders programı", "Ders tarihleri, saatleri, katılım ve değişiklikler.", listOf("Tarih aralığı")),
    AppModule("Ödev ve teslim durumu", "Verilen ödevler, teslim edilen dosyalar ve öğretmen geri bildirimi.", listOf("Ödev")),
    AppModule("Haftalık gelişim", "Soru hedefleri, doğru/yanlış/boş ve çalışma süresi.", listOf("Hafta")),
    AppModule("Sınav sonuçları", "Deneme ve sınav gelişim geçmişi.", listOf("Sınav")),
    AppModule("Konu ilerlemesi", "Tamamlanan, devam eden ve tekrar gerektiren konular.", listOf("Ders")),
    AppModule("Öğretmenle iletişim", "Öğretmen mesajları, duyurular ve dosyalar.", listOf("Mesaj")),
    AppModule("Bildirimler ve raporlar", "Ders hatırlatmaları ve eğitim gelişim raporları.", listOf("Rapor dönemi"))
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = androidx.compose.ui.graphics.Color(0xFF2457A7),
                secondary = androidx.compose.ui.graphics.Color(0xFF168477),
                background = androidx.compose.ui.graphics.Color(0xFFF5F7FB)
            )) { AppRoot() }
        }
    }
}

@Composable
private fun AppRoot() {
    var role by remember { mutableStateOf<UserRole?>(null) }
    var signedIn by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    if (role == null) RoleSelection { role = it }
    else if (!signedIn) LoginScreen(role!!, email, { email = it }, password, { password = it },
        { role = null; password = ""; ApiClient.clearSession() }, { signedIn = true })
    else Dashboard(role!!, { signedIn = false; role = null; password = ""; ApiClient.clearSession() })
}

@Composable
private fun PageFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
}

@Composable
private fun RoleSelection(onSelect: (UserRole) -> Unit) {
    PageFrame {
        Spacer(Modifier.height(26.dp))
        Text("Özel Ders Takip", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text("Öğretmen, öğrenci ve veli için eğitim yönetim platformu.")
        UserRole.values().forEach { item ->
            Card(onClick = { onSelect(item) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(item.subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Devam et  →", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("Genişletilmiş ürün arayüzü • Önizleme sürümü", style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun LoginScreen(role: UserRole, email: String, onEmail: (String) -> Unit,
    password: String, onPassword: (String) -> Unit, onBack: () -> Unit, onLoginSuccess: () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var registering by remember { mutableStateOf(false) }
    var displayName by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    PageFrame {
        Text("← Rol seçimine dön", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onBack() })
        Text(if (registering) "Öğretmen hesabı oluştur" else "${role.title} girişi",
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (registering) {
            OutlinedTextField(displayName, { displayName = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Ad soyad") }, singleLine = true)
        }
        OutlinedTextField(email, onEmail, modifier = Modifier.fillMaxWidth(), label = { Text("E-posta") }, singleLine = true)
        OutlinedTextField(password, onPassword, modifier = Modifier.fillMaxWidth(),
            label = { Text(if (registering) "Şifre (en az 10 karakter)" else "Şifre") }, singleLine = true)
        Button(
            onClick = {
                busy = true
                message = ""
                scope.launch {
                    val result = if (registering) ApiClient.registerTeacher(displayName, email, password)
                        else ApiClient.login(email, password)
                    busy = false
                    if (result.ok && result.role == role.apiRole) onLoginSuccess()
                    else {
                        ApiClient.clearSession()
                        message = if (result.ok) "Bu hesap seçtiğiniz kullanıcı türüne ait değil." else result.message
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = email.isNotBlank() && password.isNotBlank() &&
                (!registering || (role == UserRole.TEACHER && displayName.isNotBlank() && password.length >= 10)) && !busy
        ) {
            Text(if (busy) "İşleniyor..." else if (registering) "Öğretmen hesabını oluştur" else "Güvenli giriş yap")
        }
        if (role == UserRole.TEACHER) {
            TextButton(onClick = { registering = !registering; message = "" }, modifier = Modifier.fillMaxWidth()) {
                Text(if (registering) "Zaten hesabım var – giriş yap" else "İlk kez kullanıyorum – öğretmen hesabı oluştur")
            }
        }
        if (message.isNotBlank()) Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        Text("Öğrenci ve veli hesapları öğretmenin davetiyle oluşturulur. Hesap işlemleri sunucu bağlantısı gerektirir.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Dashboard(role: UserRole, onSignOut: () -> Unit) {
    var selected by remember { mutableStateOf<AppModule?>(null) }
    val modules = when (role) {
        UserRole.TEACHER -> teacherModules
        UserRole.STUDENT -> studentModules
        UserRole.PARENT -> parentModules
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ÖZEL DERS TAKİP", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(if (selected == null) "${role.title} paneli" else selected!!.title,
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = { if (selected != null) selected = null else onSignOut() }) {
                Text(if (selected != null) "Geri" else "Çıkış")
            }
        }
        Spacer(Modifier.height(10.dp))
        if (selected == null) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Eğitim yönetimi tek yerde", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Dersler • Ödevler • Müfredat • Gelişim • İletişim", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                items(modules) { module ->
                    Card(Modifier.fillMaxWidth().clickable { selected = module }, shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(module.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(module.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("›", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item {
                    Text("Modüller aşamalı olarak sunucuya bağlanıyor. Henüz bağlanmamış formlar yalnızca önizlemedir; kalıcı kayıt yaptıkları varsayılmamalıdır.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            ModuleDetail(selected!!, role)
        }
    }
}

@Composable
private fun ModuleDetail(module: AppModule, role: UserRole) {
    var values by remember(module.title) { mutableStateOf(module.fields.associateWith { "" }) }
    var note by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf("") }
    var studentsList by remember { mutableStateOf("") }
    var childrenList by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(module.title) {
        if (role == UserRole.PARENT) {
            ApiClient.get("api/v1/children").onSuccess { raw ->
                val array = JSONArray(raw)
                childrenList = (0 until array.length()).joinToString("\\n") { index ->
                    val child = array.getJSONObject(index)
                    "${child.optString("display_name")} • Sınıf: ${child.optString("grade_level", "-")} • Onay: ${child.optString("consent_status")} • ID: ${child.optString("id")}"
                }.ifBlank { "Henüz bağlı öğrenci bulunamadı." }
            }.onFailure { childrenList = "Öğrenci bilgileri alınamadı." }
        }
        if (module.title == "Öğrenciler ve veliler" && role == UserRole.TEACHER) {
            ApiClient.get("api/v1/students").onSuccess { raw ->
                val array = JSONArray(raw)
                studentsList = (0 until array.length()).joinToString("\n") { index ->
                    val student = array.getJSONObject(index)
                    "${student.optString("display_name")} • Sınıf: ${student.optString("grade_level", "-")} • ${student.optString("email")} • ID: ${student.optString("id")}"
                }.ifBlank { "Henüz öğrenci kaydı yok." }
            }.onFailure { studentsList = "Öğrenci listesi alınamadı. Sunucu bağlantısını kontrol edin." }
        }
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Text(module.description, style = MaterialTheme.typography.bodyLarge)
            if (role == UserRole.PARENT) {
                Text("Bağlı öğrenciler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(childrenList.ifBlank { "Öğrenciler yükleniyor..." }, style = MaterialTheme.typography.bodySmall)
            }
            if (module.title == "Öğrenciler ve veliler" && role == UserRole.TEACHER) {
                Text("Kayıtlı öğrenciler", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(studentsList.ifBlank { "Öğrenci listesi yükleniyor..." }, style = MaterialTheme.typography.bodySmall)
            }
            Text("Bilgi alanları", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(module.fields) { field ->
            OutlinedTextField(
                value = values[field] ?: "",
                onValueChange = { newValue -> values = values.toMutableMap().also { it[field] = newValue }; saved = false },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(field) },
                singleLine = true
            )
        }
        item {
            if (role == UserRole.TEACHER) {
                OutlinedTextField(note, { note = it; saved = false }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ek not") }, minLines = 3)
            }
            Button(onClick = {
                if (module.title == "Öğrenciler ve veliler" && role == UserRole.TEACHER) {
                    val grade = values["Sınıf"]?.toIntOrNull()
                    val name = values["Öğrenci adı"].orEmpty()
                    val email = values["E-posta"].orEmpty()
                    val year = values["Öğretim yılı"].orEmpty()
                    val tempPassword = values["Geçici şifre"].orEmpty()
                    if (grade == null || grade !in 1..12 || name.isBlank() || email.isBlank() || year.isBlank() || tempPassword.length < 10) {
                        resultMessage = "Ad, e-posta, 1-12 sınıfı, öğretim yılı ve en az 10 karakterli geçici şifre girin."
                    } else {
                        busy = true
                        resultMessage = ""
                        scope.launch {
                            val result = ApiClient.createStudent(name, email, grade, year, tempPassword)
                            busy = false
                            resultMessage = result.message
                            saved = result.ok
                        }
                    }
                } else if (module.title == "Veli hesabı oluştur" && role == UserRole.TEACHER) {
                    val studentId = values["Öğrenci ID"].orEmpty()
                    val name = values["Veli adı"].orEmpty()
                    val email = values["Veli e-posta"].orEmpty()
                    val tempPassword = values["Veli geçici şifresi"].orEmpty()
                    val relationship = values["Yakınlık"].orEmpty().ifBlank { "Veli" }
                    if (studentId.isBlank() || name.isBlank() || email.isBlank() || tempPassword.length < 10) {
                        resultMessage = "Öğrenci ID, veli adı, e-posta ve en az 10 karakterli geçici şifre girin."
                    } else {
                        busy = true
                        resultMessage = ""
                        scope.launch {
                            val result = ApiClient.createGuardian(studentId, name, email, tempPassword, relationship)
                            busy = false
                            resultMessage = result.message
                            saved = result.ok
                        }
                    }
                } else if (module.title == "Veli veri erişim onayı" && role == UserRole.PARENT) {
                    val studentId = values["Öğrenci ID"].orEmpty()
                    val granted = values["Onay (evet/hayır)"].orEmpty().trim().lowercase() in listOf("evet", "e", "yes", "true")
                    if (studentId.isBlank()) {
                        resultMessage = "Öğrenci ID girin."
                    } else {
                        busy = true
                        resultMessage = ""
                        scope.launch {
                            val result = ApiClient.updateGuardianConsent(studentId, granted)
                            busy = false
                            resultMessage = result.message
                            saved = result.ok
                        }
                    }
                } else {
                    saved = true
                    resultMessage = "Bu modülün sunucu bağlantısı sonraki geliştirme adımında tamamlanacak."
                }
            }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                Text(if (busy) "Kaydediliyor..." else if (role == UserRole.TEACHER) "Kaydet" else "Gönder")
            }
            if (resultMessage.isNotBlank()) Text(resultMessage,
                color = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall)
            if (module.title.contains("Yapay zekâ")) {
                Text("Güvenlik kuralı: Üretilen sorular öğretmen onayına kadar öğrenciye gösterilmez.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
