# API v2 — Özel Ders Takip

Base path: /api/v1. JSON UTF-8. Tüm kaynaklar HTTPS arkasında sunulmalıdır.

## Kimlik ve oturum
- POST /auth/register (öğretmen kaydı; e-posta doğrulaması önerilir)
- POST /auth/login
- POST /auth/refresh
- POST /auth/logout
- GET /me
Parolalar Argon2id veya platformun güçlü parola türetme standardıyla hashlenir. Access token kısa ömürlü, refresh token döndürülebilir ve iptal edilebilir olmalıdır.

## Öğretmen ve ilişkiler
- GET/PUT /teacher/profile
- GET/POST /students
- GET/PATCH /students/{studentId}
- POST /students/{studentId}/guardians
- GET /students/{studentId}/guardians
- DELETE /students/{studentId}/guardians/{guardianId}
- GET /students/{studentId}/overview

## Takvim ve ders
- GET/POST /lessons
- GET/PATCH/DELETE /lessons/{lessonId}
- POST /lessons/{lessonId}/attendance
- POST /lessons/{lessonId}/notes
- GET /calendar?from=&to=

## Dosya ve ödev
- POST /files/upload-intent
- PUT signed upload URL (private object storage)
- POST /files/{fileId}/complete
- GET /files/{fileId}/download-intent
- GET/POST /assignments
- GET/PATCH /assignments/{assignmentId}
- POST /assignments/{assignmentId}/recipients
- POST /assignments/{assignmentId}/submissions
- GET /assignments/{assignmentId}/submissions
- PATCH /submissions/{submissionId}/review

Dosya uzantısı tek başına güvenilir sayılmaz; MIME ve boyut doğrulanır, zararlı dosya taraması uygulanır, rastgele storage key kullanılır. İndirme URL'leri kısa süreli olmalıdır.

## Plan, müfredat ve çalışma
- GET /curriculum?grade=&subject=&academicYear=
- POST /curriculum/import (yetkili yönetici/öğretmen kontrollü kaynak içeri aktarma)
- GET/POST /plans
- PATCH /plans/{planId}
- GET/POST /study-plans
- POST /question-logs
- GET /students/{studentId}/progress

MEB içerikleri source, source_url, academic_year, verified_at alanlarıyla sürümlenir. Doğrulanmamış içerik resmî kazanım olarak yayınlanamaz.

## Sınav ve kaynak
- GET/POST /exams
- POST /exams/{examId}/results
- GET /students/{studentId}/exam-results
- GET/POST /resources
- PATCH /resources/{resourceId}/approval

## AI soru üretimi
- POST /ai/question-sets (taslak oluşturur)
- GET /ai/question-sets/{id}
- POST /ai/question-sets/{id}/approve
- POST /ai/question-sets/{id}/reject
Üretim endpoint'i varsayılan olarak pending durumunda kayıt açar. Onaysız soru seti öğrenci API'sinde görünmez. Model ve kaynak bilgisi denetim kaydına eklenir.

## İletişim ve bildirim
- GET/POST /conversations
- GET/POST /conversations/{id}/messages
- POST /messages/{id}/read
- GET/POST /announcements
- GET /notifications
- POST /notifications/{id}/read
- GET /reports/students/{studentId}?from=&to=

## Yetkilendirme değişmezleri
1. Teacher yalnızca kendi teacher_students ilişkisine bağlı öğrenciyi yönetebilir.
2. Student yalnızca kendi kaydını, kendisine atanmış içerikleri ve kendi gönderilerini görebilir.
3. Parent yalnızca guardian_student ilişkisi ve geçerli consent kaydı olan öğrencinin izin verilen raporlarını görebilir.
4. İstemciden gelen role/user_id alanlarına güvenilmez; kimlik token'dan alınır.
5. Her sorgu kaynak sahipliği/ilişkisiyle kapsamlandırılır; ID tahmin edilmesi veri sızdırmamalıdır.
6. Dosya indirme öncesi aynı yetki kontrolü tekrar yapılır.
7. Mesajlaşma konuşmasına katılmayan kullanıcı içeriği göremez.
8. AI taslağı öğretmen onayı olmadan öğrenciye açılmaz.
9. Silme, veli rızası ve veri dışa aktarma talepleri denetim iziyle ele alınır.

## Kapsam dışı
Ödeme, tahsilat, borç, gelir-gider, kazanç, fatura ve makbuz API'leri bu üründe bulunmaz.
