# Uygulama Gerçekleşme Durumu

## Bu geliştirme turunda eklenenler
- Android rol seçimi ve öğretmen/öğrenci/veli arayüz menüleri.
- Android giriş ekranı artık demo geçişi yapmaz; HTTPS API üzerinden e-posta/parola ile giriş dener ve seçilen rolü sunucu rolüyle karşılaştırır.
- Öğretmen hesabı oluşturma ekranı ve gerçek kayıt endpoint'i.
- Öğretmen panelinden öğrenci hesabı oluşturmak için API bağlantılı form.
- Android internet izni, OkHttp tabanlı API istemcisi ve değiştirilebilir API adresi.
- Cloudflare Worker + D1 backend kaynak kodu; R2 bağımlılığı kaldırıldı, dosyalar D1 içinde parçalı saklanacak şekilde düzenlendi.
- PBKDF2 parola hash'i, HMAC imzalı kısa ömürlü access token, sunucu tarafı rol/öğrenci ilişkisi kontrolleri.
- Öğrenci/veli daveti ve veli veri erişim onayı uç noktaları.
- Ders, katılım, ödev, dosya yükleme/indirme, teslim ve öğretmen değerlendirme uç noktaları.
- Ders/konu planı, MEB kazanım arama, çalışma planı, soru hedefleri, sınav sonuçları ve gelişim özeti uç noktaları.
- Kaynak kütüphanesi, öğretmen onaylı soru taslağı, konuşmalar, duyurular ve uygulama içi bildirim endpoint'leri.
- D1 ilk migration ve backend TypeScript CI kontrolü.

## Derleme/otomatik kontrol
- Android APK derlemesi: GitHub Actions run 49006984972 başarılı; debug APK artifact'i yüklendi.
- Backend TypeScript kontrolü ve yerel D1 migration testi: run 49007109131 başarılı.
- Bu kontroller kaynak kodu derleme/migration seviyesinde doğrular; gerçek Cloudflare hesabına dağıtım ve canlı uçtan uca test henüz yapılmadı.

## Henüz tamamlanmamış / canlı olmayan parçalar
- Cloudflare hesabında D1 veritabanı oluşturuldu ve Worker'a DB binding'i eklendi; ancak Worker'ın gerçek kodu henüz canlıya deploy edilmedi. R2 kullanılmıyor. Dağıtım için D1_DATABASE_ID, CLOUDFLARE_ACCOUNT_ID, CLOUDFLARE_API_TOKEN ve JWT_SECRET GitHub Actions secrets olarak tanımlanmalıdır.
- Android BuildConfig API adresi hâlâ YOUR-WORKER.workers.dev yer tutucusudur; Worker deploy edilince gerçek adresle güncellenmelidir.
- Öğrenci/veli hesap davetinin ilk şifresini güvenli teslim etme, parola değiştirme/sıfırlama ve e-posta doğrulaması tamamlanmadı.
- Access token yenileme/iptal ve rate limit tamamlanmadı.
- Dosya yüklemede MIME allowlist ve 15 MB sınırı var; antivirüs ve gerçek dosya imza taraması henüz yok.
- MEB kazanım verisi henüz içeri aktarılmadı. Boş veri tabanında resmî kazanım uydurulmaz; kaynak ve öğretim yılı doğrulanarak aktarılmalıdır.
- AI model sağlayıcısı bağlanmadı. Soru seti endpoint'i şimdilik öğretmen taslağı kaydeder; kendiliğinden AI soru üretmez.
- Android'de öğrenci oluşturma ve giriş bağlıdır; diğer modül formlarının çoğu henüz API'ye bağlanmamıştır.
- Push bildirim, PDF/CSV rapor dosyası, tam takvim arayüzü ve çevrimdışı senkronizasyon tamamlanmadı.
- KVKK aydınlatma, açık rıza, veri saklama/silme ve yedekleme süreçleri üretim öncesi tamamlanmalıdır.

## Önemli
Bu proje hâlâ geliştirme/test aşamasındadır. Gerçek öğrencilerin kişisel verilerini girmeyin ve uygulamayı üretim amaçlı kullanmayın. APK'nın derlenmesi backend'in deploy edildiği veya bütün modüllerin canlı çalıştığı anlamına gelmez.
