# Özel Ders Takip

Öğretmen, öğrenci ve veliler için Android tabanlı özel ders eğitim yönetim platformu.

## Ürün hedefi
Özel ders veren öğretmenin eğitim operasyonunu tek yerden yönetmesi: öğrenci/veli ilişkileri, ders takvimi, katılım, ödev, dosya teslimi, müfredat, çalışma planı, soru ve sınav takibi, kaynaklar, mesajlar, bildirimler ve eğitim raporları.

## Roller
- **Öğretmen:** Kendi öğrencilerini, velileri, derslerini, ödevlerini, kaynaklarını, planlarını, değerlendirmelerini ve raporlarını yönetir.
- **Öğrenci:** Kendisine atanan ders, ödev, kaynak, plan ve sınavları görür; çözüm ve çalışma kayıtları gönderir.
- **Veli:** Yalnızca ilişkilendirildiği öğrencinin izin verilen eğitim bilgilerini görüntüler.

## Kapsama dahil modüller
1. Öğretmen profili, branşlar, logo ve iletişim tercihleri.
2. Çoklu öğrenci profilleri ve veli eşleştirme.
3. Haftalık/aylık ders takvimi; yüz yüze/çevrim içi ders, iptal ve telafi.
4. Katılım, ders notları ve işlenen konular.
5. PDF, DOC, DOCX, JPG, PNG ödev/kaynak dosyaları ve öğrenci teslimi.
6. MEB kaynaklı, öğretim yılı ve kaynak adresiyle doğrulanan müfredat + öğretmen planı.
7. Öğrenciye özel haftalık çalışma planı ve günlük soru hedefleri.
8. Doğru/yanlış/boş takibi, sınav ve deneme sonuçları, konu başarı analizi.
9. Kaynak kütüphanesi.
10. Öğretmen onaylı AI soru/test taslakları.
11. Öğretmen-öğrenci-veli mesajları ve duyurular.
12. Ders/ödev/geri bildirim hatırlatmaları ve bildirim merkezi.
13. Öğrenci ve veli eğitim gelişim raporları; PDF/CSV dışa aktarma hedefi.
14. Veli onayı, rol bazlı erişim, denetim izi ve veri gizliliği.
15. Bağlantı kesintisinde güvenli taslak saklama ve senkronizasyon hedefi.

## Kesin kapsam dışı
Gelir-gider, ücret belirleme/takibi, borç, tahsilat, ödeme hatırlatması, kazanç/ciro raporu, ders paketi/ücretli ders hakkı, fatura ve makbuz özellikleri yapılmayacaktır.

## Teknik durum
- Android Jetpack Compose arayüzü genişletildi; öğretmen, öğrenci ve veli rolüne göre modül menüleri ve form önizlemeleri bulunur.
- `backend/schema.sql` eğitim iş akışlarının veri modelini içerir.
- `backend/API_V2.md` hedef API sözleşmesini ve rol/yetki kurallarını tanımlar.
- `PRODUCT_SCOPE_V2.md` tam kapsamı, `docs/IMPLEMENTATION_STATUS.md` tamamlanan ve henüz canlı olmayan parçaları açıklar.

## Önemli sınırlama
Mevcut APK bir arayüz prototipidir. Giriş ekranı gerçek kimlik doğrulaması yapmaz; formlar sunucuya kaydetmez; dosya yükleme, mesajlaşma, bildirim, AI, rapor üretimi ve MEB veri aktarımı canlı değildir. Şema/API dokümanları bu işlevlerin altyapı taslağıdır; çalışan servis oldukları anlamına gelmez. Canlı kullanımdan önce backend, özel dosya depolama, yetkilendirme, güvenlik testleri ve gerçek MEB kaynak doğrulaması tamamlanmalıdır.

## Build
GitHub Actions `ozel-ders-takip` dalındaki Android değişikliklerinde debug APK oluşturur. Actions çıktısındaki `ozel-ders-takip-debug-apk` artifact'i test amaçlıdır.
