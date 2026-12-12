# API v2 — Özel Ders Takip

Base path: `/api/v1`. JSON UTF-8. Tüm canlı trafik HTTPS üzerinden yapılmalıdır.

## Uygulanan Worker endpoint'leri
- POST /auth/register — öğretmen hesabı oluşturur.
- POST /auth/login — öğretmen/öğrenci/veli girişi.
- GET /me — geçerli oturumu döndürür.
- POST /auth/change-password — giriş yapmış kullanıcının parolasını değiştirir.
- GET /subjects — ders kataloğu.
- GET/POST /students — öğretmen öğrenci listesi ve öğrenci hesabı oluşturma.
- POST /students/{studentId}/guardians — veli hesabı/eşleştirmesi oluşturma.
- POST /guardian/consent — veli eğitim verisi erişim onayı/geri çekme.
- GET /children — velinin bağlı olduğu öğrenciler.
- GET/POST /lessons — ders listeleme ve öğretmen ders oluşturma.
- POST /attendance — katılım kaydı.
- GET/POST /assignments — ödev listeleme/oluşturma.
- POST /assignments/{assignmentId}/files — ödev dosyası ekleme.
- POST /submissions, GET /submissions, PATCH /submissions/{id}/review — öğrenci teslimi ve öğretmen değerlendirmesi.
- POST /files, GET /files/{fileId} — D1 tabanlı özel dosya yükleme/indirme.
- GET /curriculum — doğrulanmış MEB kazanım arama (veri içe aktarımı ayrıca gerekir).
- GET/POST /plans — öğretmen planı.
- GET/POST /study-plans — öğrenci çalışma planı.
- POST /question-logs, GET /students/progress — soru kaydı ve gelişim özeti.
- POST /exams, POST /exams/results — sınav ve sonuç kaydı.
- GET/POST /resources — kaynak kütüphanesi.
- GET/POST /question-sets, POST /question-sets/{id}/approve — öğretmen taslağı ve onay.
- POST /conversations, GET/POST /conversations/{id}/messages — konuşmalar.
- GET/POST /announcements — duyurular.
- GET/POST /notifications — uygulama içi bildirim kayıtları.

## Henüz uygulanmayan API hedefleri
Parola yenileme/iptal, e-posta doğrulama, tam öğretmen profil güncelleme, curriculum import yönetim ekranı, push bildirim sağlayıcısı, PDF/CSV rapor üretimi ve harici AI soru üretim sağlayıcısı.

## Güvenlik değişmezleri
1. İstemcinin gönderdiği role/user_id değerine güvenilmez; kullanıcı token'dan belirlenir.
2. Öğretmen yalnızca kendi teacher_students ilişkisine bağlı öğrencileri yönetebilir.
3. Öğrenci yalnızca kendisine atanmış içerik ve kendi teslimlerini görür.
4. Veli yalnızca guardian_student bağlantısı ve granted onayı olan öğrencinin izin verilen verisini görür.
5. Dosya indirme öncesi kaynak sahipliği ve öğrenci/veli ilişkisi yeniden kontrol edilir.
6. AI taslak endpoint'i dış model çağırmaz; öğretmen tarafından girilen taslağı pending kaydeder. Öğrenci onaysız taslağı göremez.

## Dosyalar
- POST /files?purpose=assignment|submission|resource|profile|branding|exam
- Header: Content-Type ve X-File-Name
- İzin verilen MIME: PDF, DOC, DOCX, JPEG, PNG. Üst sınır 15 MB.
- Dosyalar Cloudflare D1 içinde parçalı olarak saklanır; erişim her indirmede kullanıcı/ödev/veli yetkisiyle denetlenir. Dosya başına üst sınır 15 MB. D1 ücretsiz depolama kotası izlenmelidir.

## Kapsam dışı
Ödeme, tahsilat, borç, gelir-gider, kazanç, fatura ve makbuz endpoint'leri yoktur.
