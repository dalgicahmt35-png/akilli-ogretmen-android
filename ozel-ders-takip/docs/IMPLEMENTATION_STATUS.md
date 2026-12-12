# Uygulama Gerçekleşme Durumu

## Bu commit ile hazırlananlar
- Ürün kapsamı v2 ve 8. madde hariç kapsam sınırı.
- Ders oturumları, devam, ders notları, çalışma planı, sınav, konu hâkimiyeti, soru seti, mesaj, duyuru, bildirim, öğretmen profili, veli onayı ve denetim tablolarını içeren genişletilmiş SQLite/D1 şeması.
- API v2 uç noktaları ve sunucu tarafı rol/ilişki yetki kuralları.

## Henüz canlı/çalışır sayılmayanlar
- Gerçek kayıt/giriş ve parola doğrulaması.
- Canlı API ve barındırılan veritabanı.
- R2/private object storage dosya yükleme/indirme.
- Takvim senkronizasyonu ve push bildirim.
- Gerçek mesajlaşma, AI sağlayıcısı ve soru üretimi.
- Doğrulanmış MEB kazanım veri seti.
- PDF/CSV rapor üretiminin sunucu tarafı.
- KVKK hukuki metinleri ve operasyonel süreçleri.

## Dikkat
Android arayüzü örnek verilerle çalışan bir prototiptir. Özelliklerin şemada/API sözleşmesinde tanımlı olması, ilgili ekranın veya servisinin tamamlandığı anlamına gelmez. Gerçek kullanıcı verisi kullanmadan önce kimlik, yetkilendirme, dosya erişimi ve yedekleme testleri tamamlanmalıdır.
