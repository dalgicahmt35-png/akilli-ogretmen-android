# Akıllı Öğretmen (Android)

Türkçe, öğrenci seviyesine göre açıklama yapan ödev yardımcısı.

## Uygulama özellikleri

- Kamerayla ödev fotoğrafı çekme veya galeriden seçme.
- 1–12. sınıf seviyesi ve ders seçimi.
- Adım adım öğrenme, konu açıklama ve benzer soru çözme.
- Fotoğrafı sunucuya gönderip yapay zekâdan Türkçe açıklama alma.

## Ücretsiz yapay zekâ bağlantısını kurma

Bu sürüm, OpenAI yerine Google Gemini API kullanır. Varsayılan model `gemini-2.5-flash-lite` modelidir. Google'ın fiyatlandırma sayfasında bu model için ücretsiz katman gösterilmektedir; ücretsiz kullanım kota ve hız sınırlarına tabidir, sürekli/sınırsız kullanım garantisi yoktur. Ücretsiz katmanda gönderilen içerikler Google ürünlerini geliştirmek için kullanılabilir. Hassas veya kişisel bilgi içeren fotoğrafları göndermeyin.

### 1. Google Gemini API anahtarı al

1. [Google AI Studio](https://aistudio.google.com/app/apikey) sayfasını aç.
2. Google hesabınla giriş yap.
3. API key oluştur.
4. Anahtarı kimseyle paylaşma; uygulamaya veya GitHub'a yazma.

### 2. Ücretsiz Cloudflare Worker oluştur

1. [Cloudflare kayıt sayfasından](https://dash.cloudflare.com/sign-up) ücretsiz hesap oluştur veya giriş yap.
2. **Workers & Pages** bölümünden yeni bir Worker oluştur.
3. Bu depodaki `backend/worker.js` dosyasının tamamını Worker kod editörüne yapıştır.
4. **Deploy** düğmesine bas.
5. Worker'ın verdiği HTTPS adresini kopyala (ör. `https://....workers.dev`).

### 3. Worker gizli değerlerini tanımla

Worker sayfasında **Settings → Variables and Secrets** bölümüne gir. İki değeri de **Secret** türünde ekle:

- `GEMINI_API_KEY`: Google AI Studio'dan aldığın anahtar.
- `APP_ACCESS_TOKEN`: Kendin oluşturacağın, en az 32 karakterlik tahmin edilmesi zor bir erişim kodu.

Kaydet ve Worker'ı yeniden Deploy et. Google AI Studio ücretsiz katmanının geçerli kota ve şartları için [resmî fiyatlandırma sayfasını](https://ai.google.dev/gemini-api/docs/pricing) kontrol et.

### 4. Uygulamaya bağla

1. Akıllı Öğretmen uygulamasında **Yapay zekâ bağlantı ayarları** bölümünü aç.
2. **Güvenli sunucu adresi** alanına Cloudflare'ın verdiği HTTPS adresini yapıştır.
3. **Uygulama erişim kodu** alanına Cloudflare'da `APP_ACCESS_TOKEN` için belirlediğin kodun aynısını gir.
4. Fotoğrafı ekleyip **Öğrenmeye başla** düğmesine bas.

Adresin sonuna `/analyze` ekleme; Worker kök adresinden POST isteği kabul eder.

## Güvenlik ve sınırlar

- Google API anahtarını uygulamaya, GitHub'a veya sohbete yazma; yalnızca Cloudflare Secret olarak sakla.
- Uygulamadaki erişim kodu APK'dan çıkarılabileceği için tek başına güçlü kimlik doğrulama değildir. Gerçek kullanımda Cloudflare tarafında hız sınırlaması ve kötüye kullanım koruması eklenmelidir.
- Ücretsiz API kotası dolarsa Google geçici olarak istekleri sınırlandırabilir; bu durumda bir süre sonra tekrar denemek gerekir. Ücretli kullanıma otomatik geçiş yapma zorunluluğu yoktur; ücretli katmanı etkinleştirme.
- Fotoğraflarda öğrenci adı, okul, adres gibi kişisel bilgileri kadrajdan çıkarmak en güvenlisidir.

## Şu anki sınır

Kod Gemini API'ye geçecek şekilde hazırlanmıştır. Ancak senin Google AI Studio anahtarın ve Cloudflare hesabın olmadan Worker'ı senin hesabında dağıtamam. Bu iki ücretsiz hesap/kurulum tamamlanmadan fotoğraf analizi çalışmaz. Şifre veya API anahtarını sohbete gönderme.

## Derleme

`main` dalındaki değişiklikler GitHub Actions ile debug APK olarak derlenir. Başarılı derlemede `akilli-ogretmen-debug-apk` artifact'i ilgili Actions çalışmasının Artifacts bölümünde görünür.

## Teknoloji

- Kotlin ve Jetpack Compose
- Cloudflare Workers
- Google Gemini API (`gemini-2.5-flash-lite`)
