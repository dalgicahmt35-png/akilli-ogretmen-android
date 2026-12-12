# Akıllı Öğretmen (Android)

Türkçe, öğrenci seviyesine göre açıklama yapan ödev yardımcısı.

## Android uygulamasındaki özellikler

- Kamerayla ödev fotoğrafı çekme.
- Galeriden fotoğraf seçme, önizleme, değiştirme ve kaldırma.
- 1–12. sınıf seviyesi seçimi.
- Matematik, Türkçe, Fen, İngilizce, Sosyal ve Diğer dersleri.
- Adım adım öğrenme, konu açıklama ve benzer soru çözme modları.
- Öğrencinin takıldığı yeri yazabileceği alan.
- Fotoğrafı küçültüp JPEG olarak güvenli sunucuya gönderme.
- Yapay zekâ yanıtını uygulama içinde gösterme.
- Sunucu adresini uygulama içinden kaydetme.
- API anahtarını APK içinde tutmama.

## Yapay zekâ bağlantısını etkinleştirme

Uygulama ile güvenli AI sunucusu arasındaki istemci bağlantısı hazırdır. API anahtarını APK içine koymamak için sunucu kodu backend/worker.js dosyasındadır.

1. Cloudflare hesabında Workers & Pages bölümünden yeni bir Worker oluştur.
2. backend/worker.js içeriğini Worker editörüne yapıştırıp Deploy et.
3. Worker ayarlarında Settings → Variables and Secrets bölümüne OPENAI_API_KEY adlı Secret ekle. Değer olarak kendi OpenAI API anahtarını gir.
4. İsteğe bağlı olarak OPENAI_MODEL değişkenini ekleyebilirsin. Varsayılan model gpt-4o-mini olarak ayarlanmıştır.
5. Worker'ın HTTPS adresini kopyala.
6. Android uygulamasında Yapay zekâ bağlantı ayarları alanına bu adresi yapıştır ve kaydet. Sonra fotoğraf veya soru ile Öğrenmeye başla düğmesini kullan.

**Önemli:** OpenAI API kullanımı ücretlendirmeye tabi olabilir; API hesabında faturalandırma ve kullanım limitlerini kendin ayarlamalısın. API anahtarını GitHub'a, uygulamaya veya sohbete yazma. Worker HTTPS uç noktasıdır ve isteklerde APP_ACCESS_TOKEN doğrulaması yapar. Buna ek olarak gerçek kullanımdan önce Cloudflare tarafında hız sınırlaması eklenmesi önerilir. Çocukların fotoğraflarında isim, okul, adres gibi kişisel bilgileri kadrajdan çıkarmak en güvenlisidir.

## Şu anki sınır

Bu depo Android uygulamasını ve sunucu tarafı bağlantı kodunu içerir. Cloudflare Worker'ın senin hesabında dağıtılması ve OpenAI API anahtarının Secret olarak eklenmesi henüz yapılmış değildir. Bu iki kurulum tamamlanmadan gerçek AI analizi çalışmaz. API anahtarı veya hesap şifresi paylaşmana gerek yoktur.

## Derleme

main dalına gönderilen her değişiklik GitHub Actions ile debug APK olarak derlenir. Başarılı derleme sonunda akilli-ogretmen-debug-apk adlı artifact, ilgili Actions çalışmasının Artifacts bölümünde görünür.

## Teknoloji

- Kotlin ve Jetpack Compose
- Android Gradle Plugin
- Cloudflare Workers (güvenli API aracısı)
- OpenAI Chat Completions API (sunucu tarafı)
