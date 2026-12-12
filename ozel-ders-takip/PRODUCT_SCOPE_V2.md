# Özel Ders Takip — Ürün Kapsamı v2

## Kesin kapsam
Bu uygulama özel ders veren öğretmenin eğitim operasyonunu tek yerden yönetir. Öğretmen, öğrenci ve veli için ayrı rol ve yetki vardır. Bir öğretmen çok sayıda öğrenciye, bir öğrenci de yetkili velilerine bağlanabilir.

## Kapsama dahil modüller
1. **Öğretmen profili ve yönetim:** profil, branşlar, iletişim tercihleri, logo/kurumsal görünüm, öğrenci listesi, öğrenci profilleri, veli eşleştirme, özel öğretmen notları.
2. **Ders takvimi:** haftalık/aylık takvim, bireysel ders oturumları, saat ve süre, yüz yüze/çevrim içi ders, bağlantı/adres, iptal/erteleme/telafi, ders geçmişi.
3. **Katılım:** geldi, gelmedi, geç kaldı, mazeretli; oturum notları ve işlenen konular.
4. **Ödev ve dosyalar:** PDF/DOC/DOCX/JPG/PNG yükleme, öğrenciye veya gruba atama, teslim tarihi, öğrenci dosya teslimi, tekrar gönderim, öğretmen değerlendirmesi ve geri bildirim.
5. **Müfredat ve plan:** sürüm/yıl kaynağı kaydedilmiş doğrulanmış MEB kazanımları, öğretmenin özel yıllık/haftalık planı, öğrenciye özel çalışma planı. Kaynağı doğrulanmayan MEB kazanımı resmî içerik gibi gösterilmez.
6. **Soru hedefleri:** günlük ders/konu hedefi, doğru/yanlış/boş sayısı, geçmişe dönük kayıt, hedef tamamlama ve başarı yüzdesi.
7. **Sınavlar:** deneme/quiz tanımlama, öğrenci bazında ders sonuçları, puan, doğru/yanlış/boş, sınav geçmişi ve gelişim grafikleri.
8. **Konu hâkimiyeti:** konu bazlı yüzde, tekrar gerekli/tamamlandı/devam ediyor durumu, zayıf konuların raporlanması.
9. **Kaynak kütüphanesi:** öğretmenin kitap/doküman bağlantısı ve dosyaları, konu etiketleri, öğrenciye kaynak atama.
10. **AI destekli çalışma:** öğretmenin verdiği konu ve seviyeye göre taslak soru/test/çalışma üretimi; kaynak referansları; öğretmen onayı olmadan öğrenciye yayınlanmama. AI çıktıları MEB kazanımı diye etiketlenmez.
11. **İletişim:** öğretmen-öğrenci/veli konuşmaları, duyurular, dosya eki, okundu bilgisi.
12. **Bildirimler:** yeni ödev, yaklaşan teslim, ders hatırlatma, ders değişikliği, yeni geri bildirim, duyuru.
13. **Raporlar:** öğrenci ve veli için ders katılımı, ödev tamamlama, soru sonuçları, sınav gelişimi, konu ilerlemesi; PDF/CSV dışa aktarma.
14. **Veri ve gizlilik:** rol bazlı sunucu yetkisi, veli-öğrenci bağlantı kontrolü, dosya erişim kontrolü, veli bilgilendirme/onay kayıtları, denetim izi, veri dışa aktarma/silme talepleri.
15. **Çevrimdışı tolerans:** ağ yokken taslak not ve çalışma kayıtlarının cihazda bekletilmesi; bağlantı gelince senkronizasyon. Hassas dosyalar yerel depoda açık biçimde tutulmaz.

## Kesin kapsam dışı
- Öğretmenin gelir-gider defteri.
- Öğrenci ücretleri, borç, tahsilat, ödeme takibi ve ödeme hatırlatmaları.
- Öğretmen kazanç/ciro/finans raporları.
- Makbuz/fatura veya ödeme belgesi üretimi.
- Ders doluluk oranını ticari gelir göstergesi olarak izleme.
- Ücretli ders paketleri ve kalan ücretli ders hakları.

## Roller ve görünürlük
- **Öğretmen:** kendi öğrencilerini, derslerini, ödevlerini, kaynaklarını, planlarını, raporlarını ve konuşmalarını yönetir.
- **Öğrenci:** yalnızca kendisine atanmış ders, ödev, kaynak, plan, sınav ve raporları görür; çözüm ve çalışma kaydı gönderir.
- **Veli:** yalnızca açıkça ilişkilendirildiği öğrencinin eğitim bilgilerini görür; öğretmen/öğrenci adına işlem yapamaz.

## Gerçekleştirme sırası
A. Android modül ekranları ve yerel prototip etkileşimleri.
B. Kimlik doğrulama, API ve veritabanı; rol/ilişki yetkileri.
C. Takvim, öğrenci/veli yönetimi, ödev ve güvenli dosya akışı.
D. Soru hedefleri, sınavlar, müfredat ve raporlar.
E. Mesaj, bildirim, kaynak kütüphanesi ve AI taslak üretimi.
F. Çevrimdışı senkronizasyon, KVKK kontrolleri, test ve dağıtım.

## Üretim öncesi zorunluluklar
Bu kapsam dokümanı özellik hedefidir; canlı sunucu, gerçek hesap, dosya saklama, push bildirim veya AI servisi kurulduğu anlamına gelmez. Harici servis kurulumu için ilgili hesap ve gizli anahtarlar gerekir. Parola/anahtar Git deposuna yazılmaz.
