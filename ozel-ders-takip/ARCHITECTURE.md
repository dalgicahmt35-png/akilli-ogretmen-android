# Teknik Mimari Taslağı

## Android
- Kotlin + Jetpack Compose.
- Tek uygulama, giriş yapan kullanıcının rolüne göre farklı ana ekran.
- Dosya seçimi Android belge seçici ile yapılır.
- Dosya türü ve boyutu yükleme öncesi doğrulanır.
- Çevrimdışı taslak desteği sonraki iterasyonda eklenebilir.

## Sunucu
İlk gerçek çok kullanıcılı sürüm için kimlik doğrulama, ilişkisel veri tabanı ve özel dosya depolaması olan bir backend gerekir. Android uygulamasında yönetici/öğretmen yetkisi taklit edilmemelidir; tüm kritik işlemler sunucuda doğrulanmalıdır.

Önerilen mantıksal servisler:
- Authentication & role authorization
- Students & guardian links
- Assignments & submissions
- Curriculum & weekly plans
- Daily question logs
- Resources & generated question sets
- Reports & notifications

## Temel veri varlıkları
- User(id, displayName, email, role, status)
- StudentProfile(userId, gradeLevel, academicYear)
- GuardianStudent(guardianUserId, studentUserId, relationship)
- Subject(id, name)
- CurriculumOutcome(id, gradeLevel, subjectId, unit, outcomeCode, description, source, academicYear)
- TeacherPlan(id, teacherId, studentId?, subjectId, outcomeId?, topic, plannedWeek, status)
- Assignment(id, teacherId, title, description, subjectId, topic, dueAt, status)
- AssignmentRecipient(assignmentId, studentId)
- FileAsset(id, ownerId, storageKey, fileName, mimeType, sizeBytes, purpose)
- Submission(id, assignmentId, studentId, submittedAt, status, teacherFeedback)
- DailyQuestionLog(id, studentId, date, subjectId, topic, target, correct, wrong, blank)
- Resource(id, teacherId, subjectId, topic, fileAssetId, approvalStatus)
- QuestionSet(id, teacherId, studentId?, subjectId, topic, difficulty, sourceResourceId?, status)

## Güvenlik ve gizlilik
- Öğretmen yalnızca kendi öğrencilerine erişir.
- Öğrenci yalnızca kendi kayıtlarına ve kendisine atanmış ödevlere erişir.
- Veli yalnızca açıkça eşleştirilmiş öğrenci kayıtlarına erişir.
- Dosya indirme bağlantıları süreli ve yetkilendirilmiş olmalıdır.
- Denetim kaydı: rol, işlem, zaman ve hedef kayıt.
- KVKK ve çocuk verileri için veri minimizasyonu ve saklama politikası uygulanmalıdır.

## MEB müfredatı
MEB kazanımları sürüm/yıl bilgisiyle saklanmalıdır. Müfredat içeriği uygulamaya sabit kod olarak gömülmemeli; güncellenebilir veri olarak sunulmalıdır. Resmî kaynak ve kullanım koşulları doğrulanmadan içerik topluca kopyalanmamalıdır.
