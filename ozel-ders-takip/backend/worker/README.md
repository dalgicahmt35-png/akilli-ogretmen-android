# Cloudflare Worker API

## Gerekli kaynaklar
- Cloudflare Workers
- D1 veritabanı
- Private R2 bucket
- Worker secret: JWT_SECRET (en az 32 rastgele karakter)

## Kurulum
1. Cloudflare hesabında `ozel-ders-takip-db` adlı D1 veritabanı oluşturun.
2. `ozel-ders-takip-private-files` adlı R2 bucket oluşturun. Public access açmayın.
3. D1 database ID değerini wrangler.toml içindeki `00000000-0000-0000-0000-000000000000` yer tutucusuyla değiştirin.
4. APP_ORIGIN değerini gerçek uygulama web istemcisi alan adıyla değiştirin. Native Android için CORS origin davranışı cihaz ağ katmanına göre ayrıca test edilmelidir.
5. Bu dizinde `npm install` çalıştırın.
6. `npx wrangler secret put JWT_SECRET` ile gizli anahtar tanımlayın. Anahtarı Git'e veya sohbet mesajına koymayın.
7. `npm run db:remote` ile migration uygulayın.
8. `npm run deploy` ile Worker yayınlayın.
9. `/health` endpoint'ini kontrol edin.
10. GitHub deposunda Settings → Secrets and variables → Actions → Variables bölümüne `API_BASE_URL` adlı repository variable ekleyip Worker adresini (sonunda `/` olacak şekilde) yazın. Sonraki APK derlemesi bu adresi otomatik kullanır.

## Güvenlik
- Öğretmen hesabı kayıt endpoint'i açıktır; öğrenci/veli hesapları yönetim davetiyle oluşturulacak şekilde genişletilmelidir.
- Parolalar PBKDF2-HMAC-SHA256 (310.000 iterasyon, 256 bit) ile hashlenir.
- JWT 1 saat geçerlidir. Bu ilk altyapı sürümünde refresh token/oturum iptali henüz yoktur.
- Dosyalar R2 private bucket içinde tutulur; public URL üretilmez. İndirme için oturum gerekir.
- Dosya yükleme sınırı 15 MB; uzantı değil MIME allowlist uygulanır. Üretim öncesi antivirüs taraması ve içerik imza kontrolü eklenmelidir.
- Rate limit, e-posta doğrulaması, parola sıfırlama, KVKK aydınlatma/onay ekranları ve kapsamlı audit log üretimden önce eklenmelidir.
- MEB kazanım kayıtları kaynağı ve öğretim yılı doğrulanmadan içeri aktarılmamalıdır.

## İlk endpoint'ler
POST /api/v1/auth/register (öğretmen)
POST /api/v1/auth/login
GET /api/v1/me
GET/POST /api/v1/students (öğretmen)
GET/POST /api/v1/lessons
GET/POST /api/v1/assignments
POST /api/v1/question-logs
GET /api/v1/students/progress
GET /api/v1/messages
POST /api/v1/announcements
POST /api/v1/files?purpose=resource
GET /api/v1/files/{fileId}

Bu kaynaklar henüz Cloudflare hesabına dağıtılmadı. Hesap kimliği, D1 ID ve gizli anahtar kullanıcı hesabında oluşturulmalıdır.
