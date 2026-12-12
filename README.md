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
- Sunucu adresini ve uygulama erişim kodunu uygulama içinden kaydetme.
- OpenAI API anahtarını APK içinde tutmama.

## Yapay zekâ bağlantısını etkinleştirme

**Önemli:** Android uygulaması tek başına fotoğrafı analiz etmez. Önce Cloudflare Worker sunucusu kurulmalı ve iki gizli değer tanımlanmalıdır. Bu kurulum yapılmadıysa uygulamanın sunucu adresi ve erişim kodu istemesi normaldir; fotoğraf analizi başlamaz.

### 1. Cloudflare Worker oluştur

1. Cloudflare hesabına gir ve **Workers & Pages** bölümünü aç.
2. Yeni bir Worker oluştur.
3. Bu depodaki `backend/worker.js` dosyasının tamamını Worker kod editörüne yapıştır.
4. **Deploy** düğmesine bas.

### 2. İki Secret tanımla

Worker'ın **Settings → Variables and Secrets** bölümünde aşağıdaki iki değeri ayrı ayrı **Secret** türünde ekle:

- `OPENAI_API_KEY`: OpenAI platformundan alınan API anahtarı. Bu anahtarı uygulamaya veya GitHub'a yazma.
- `APP_ACCESS_TOKEN`: Kendin oluşturacağın uzun ve tahmin edilmesi zor bir erişim kodu. Örneğin en az 32 karakterlik rastgele harf ve rakam kullan. Bu kodu yalnızca Cloudflare Worker Secret alanına ve kendi uygulamandaki erişim kodu alanına gir.

İki Secret eklendikten sonra Worker'ı yeniden Deploy et. OpenAI API kullanımı ücretli olabilir; API hesabında faturalandırma ve kullanım limitlerini kontrol et.

### 3. Uygulamaya sunucu bilgilerini gir

1. Worker'ın **HTTPS** adresini kopyala. Genellikle `https://....workers.dev` biçimindedir.
2. Akıllı Öğretmen uygulamasında **Yapay zekâ bağlantı ayarları** bölümünü aç.
3. **Güvenli sunucu adresi** alanına Worker'ın HTTPS adresini yapıştır.
4. **Uygulama erişim kodu** alanına, Cloudflare'da `APP_ACCESS_TOKEN` için belirlediğin kodun aynısını gir.
5. Ödev fotoğrafını ekleyip **Öğrenmeye başla** düğmesine bas.

**İki bilgi birbiriyle eşleşmelidir:** Uygulamadaki erişim kodu, Cloudflare'daki `APP_ACCESS_TOKEN` Secret değerinin aynısı olmalıdır. Yanlış veya eksik kodda sunucu isteği reddeder. Worker kodu istekleri POST olarak kabul eder; adresin sonuna özel bir yol eklemek zorunlu değildir.

## Güvenlik ve gizlilik

- OpenAI API anahtarını uygulamaya, GitHub'a veya sohbete yazma.
- Uygulamadaki erişim kodu, APK'dan çıkarılabileceği için tek başına güçlü kimlik doğrulama sayılmaz. Gerçek kullanımdan önce Cloudflare tarafında hız sınırlaması ve kötüye kullanım koruması eklenmelidir.
- Çocukların fotoğraflarında isim, okul, adres gibi kişisel bilgileri kadrajdan çıkarmak en güvenlisidir.
- Sunucu bağlantısı HTTPS olmalıdır.

## Şu anki sınır

Bu depo Android uygulamasını ve sunucu tarafı bağlantı kodunu içerir. Cloudflare Worker'ın senin hesabında dağıtılması ve yukarıdaki iki Secret'ın eklenmesi henüz yapılmış değildir. Bu işlemler tamamlanmadan gerçek yapay zekâ analizi çalışmaz. API anahtarı veya hesap şifresi paylaşmana gerek yoktur.

## Derleme

`main` dalına gönderilen her değişiklik GitHub Actions ile debug APK olarak derlenir. Başarılı derleme sonunda `akilli-ogretmen-debug-apk` adlı artifact, ilgili Actions çalışmasının Artifacts bölümünde görünür.

## Teknoloji

- Kotlin ve Jetpack Compose
- Android Gradle Plugin
- Cloudflare Workers (güvenli API aracısı)
- OpenAI Chat Completions API (sunucu tarafı)
