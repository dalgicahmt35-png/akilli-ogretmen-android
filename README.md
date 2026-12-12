# Akıllı Öğretmen (Android)

Fotoğrafını çektiğiniz veya seçtiğiniz ödevleri anlamanıza yardımcı olacak Android uygulaması.

## İlk sürüm
- Türkçe Android arayüzü.
- Galeriden ödev fotoğrafı seçme.
- Öğrencinin takıldığı konuyu yazabileceği alan.
- Yapay zekâ öğretmen bağlantısı için başlangıç noktası.

**Dürüst durum notu:** Bu ilk sürüm fotoğrafı henüz yapay zekâya göndermez ve soruları çözmez. Şu anda fotoğraf seçme ekranı ve uygulama iskeleti hazır. Sonraki aşamada güvenli sunucu üzerinden görsel analizi ve adım adım öğretme özelliği eklenecek. Gizli API anahtarları APK içine konulmayacak.

## APK derlemesi
GitHub Actions, `main` dalına gönderilen değişikliklerde Android debug APK'sını derler. Başarılı derleme sonunda APK, Actions çalışmasının **Artifacts** bölümünde bulunur.

## Teknoloji
- Kotlin
- Jetpack Compose
- Android Gradle Plugin
