# Rentix
Müşterilerin araç arayıp kiralayabildiği, personelin teslim ve iade işlemlerini yürüttüğü ve yöneticinin araçları ve fiyatları yönettiği bir araç kiralama sistemi.

# Kullanılan Teknolojiler

| Alan | Teknoloji |
|---|---|
| Backend | Java 25, Spring Boot |
| Frontend | Thymeleaf, HTML, CSS |
| Veritabanı | H2 (dosya tabanlı) |
| Unit / Integration Test | JUnit 5, Mockito |
| E2E Test | Selenium |
| CI/CD | Jenkins |
| AI Test Ajanı | Ollama (yerel LLM) |


# Geliştirme Adımları

- [x] Adım 1: Spring Boot proje iskeleti
  - Spring Boot projesi oluşturuldu, ana sayfa ve H2 veritabanı ayarlandı.
- [x] Adım 2: Kullanıcı entity ve repository
  - Kullanıcı tablosu (users) ve roller eklendi: ADMIN, PERSONEL, MUSTERI.
  - Kullanıcı işlemleri için UserRepository yazıldı.
- [x] Adım 3: Giriş sistemi ve roller
  - Spring Security ile giriş ve çıkış eklendi, şifreler BCrypt ile saklanıyor.
  - Rol bazlı yetkilendirme eklendi: /admin sadece ADMIN, /personel ADMIN ve PERSONEL, /musteri sadece MUSTERI.
  - Uygulama ilk açılışta 3 örnek kullanıcı oluşturuyor (admin, personel, musteri).
  - Yetkisiz erişimde "Erişim Yok" sayfası gösteriliyor.
- [x] Adım 4: Kayıt ol sayfası
  - Yeni müşteriler için kayıt sayfası eklendi.
  - Kayıt kuralları: kullanıcı adı benzersiz, şifre en az 6 karakter, en az 21 yaş, ehliyet en az 2 yıllık.
  - Kayıt olan kullanıcıya otomatik olarak MUSTERI rolü veriliyor.
- [x] Adım 5: Profil ve kullanıcı yönetimi
  - Kullanıcılar profil sayfasından bilgilerini görüp ad soyad ve e-postalarını güncelleyebiliyor.
  - Admin, kullanıcıları listeleyip rollerini değiştirebiliyor ve hesaplarını dondurup açabiliyor.
  - Admin kendi rolünü değiştiremiyor ve kendi hesabını donduramıyor.
  - Kullanıcı modülü tamamlandı (giriş/çıkış, kayıt, rol bazlı yetki, profil, kullanıcı yönetimi).
- [x] Adım 6: Araç tablosu ve araç listeleme
  - Araç tablosu (cars) eklendi: marka, model, yıl, plaka, kategori, vites, yakıt, günlük fiyat, kilometre, durum.
  - Kategori, vites, yakıt ve durum alanları için enum'lar tanımlandı.
  - Uygulama ilk açılışta 6 örnek araç ekliyor.
  - Herkese açık araç listeleme sayfası eklendi (/araclar).
- [x] Adım 7: Admin araç yönetimi
  - Admin için araç ekleme, düzenleme ve silme ekranları eklendi (/admin/cars).
  - Kurallar: plaka benzersiz, model yılı 2000 ile gelecek yıl arası, günlük fiyat 0'dan büyük, kilometre negatif olamaz.
  - Kirada olan araç silinemiyor.
- [x] Adım 8: Araç arama ve filtreleme
  - Araç listesine filtre formu eklendi: marka/model arama, kategori, vites, yakıt, fiyat aralığı, sadece müsait araçlar.
  - Hatalı fiyat aralığında (negatif fiyat ya da en düşük > en yüksek) uyarı gösteriliyor.
  - Araç modülü tamamlandı (listeleme, ekleme, düzenleme, silme, arama/filtreleme).
- [x] Adım 9: Rezervasyon tablosu ve fiyat hesaplama
  - Rezervasyon tablosu (reservations) ve durumları eklendi: REZERVE, AKTIF, TAMAMLANDI, IPTAL.
  - Fiyat hesaplama sınıfı (PriceCalculator) yazıldı:
    - Gün sayısı en az 1, en fazla 30.
    - 7-13 gün %10, 14+ gün %15 indirim.
    - Tam sigorta günlük 250 TL, çocuk koltuğu günlük 100 TL.
  - Araç detay sayfası eklendi, seçilen tarih ve ekstralara göre fiyat dökümü gösteriliyor.
- [x] Adım 10: Rezervasyon oluşturma ve tarih çakışma kontrolü
  - Müşteriler araç detay sayfasından rezervasyon yapabiliyor.
  - Aynı araç çakışan tarihlere iki kez kiralanamıyor (bitiş günü yeni rezervasyonun başlangıcı olabilir).
  - Bakımdaki araç kiralanamıyor, geçmiş tarihe rezervasyon yapılamıyor, sadece MUSTERI rolü rezervasyon yapabiliyor.
  - Araç detay sayfasında aracın dolu tarihleri gösteriliyor.
  - Rezervasyonu olan araç silinemiyor.
- [x] Adım 11: Rezervasyonlarım ve iptal
  - Müşteriler kendi rezervasyonlarını listeleyebiliyor (/rezervasyon/listem).
  - İptal politikası: başlangıca 2+ gün varsa tam iade, daha az kaldıysa %50 iade.
  - Sadece REZERVE durumundaki ve başlangıç tarihi geçmemiş rezervasyonlar iptal edilebiliyor.
  - Kullanıcı sadece kendi rezervasyonunu iptal edebiliyor.
  - Rezervasyon modülü tamamlandı (fiyat hesaplama, oluşturma, çakışma kontrolü, listeleme, iptal).
- [x] Adım 12: Personel teslim ve iade işlemleri
  - Personel panelinde teslim edilecek (REZERVE) ve iade beklenen (AKTIF) rezervasyonlar listeleniyor.
  - Teslimde rezervasyon AKTIF, araç KIRADA oluyor ve aracın kilometresi kaydediliyor.
  - İadede dönüş kilometresi giriliyor, rezervasyon TAMAMLANDI ve araç tekrar MUSAIT oluyor.
  - Kurallar: başlangıç tarihinden önce teslim yok, bakımdaki/kiradaki araç teslim edilemez, iade km'si teslim km'sinden küçük olamaz.
- [x] Adım 13: Geç teslim cezası ve admin raporu
  - Geç teslimde geciken her gün için günlük fiyatın 1,5 katı ceza hesaplanıyor.
  - Personel panelinde gecikmiş iadeler işaretleniyor, müşteri cezayı kendi listesinde görüyor.
  - Admin rapor sayfası eklendi: araç durumları, doluluk oranı, rezervasyon durumları, toplam gelir, en çok kiralanan 3 araç.
  - Teslim/İade modülü tamamlandı (personel ekranı, teslim, iade, geç teslim cezası, rapor).
  - Uygulama tarafı tamamlandı: 4 modül, 20 özellik.
- [x] Adım 14: Unit testler
  - JUnit 5 ve Mockito ile servis katmanı için unit testler yazıldı.
  - Test sınıfları: PriceCalculatorTest, UserServiceTest, CarServiceTest, ReservationServiceTest, DeliveryServiceTest, ReportServiceTest.
  - Repository'ler Mockito ile mock'landı, testler veritabanı kullanmıyor.
  - Sınır değerler test edildi: indirim günleri (6/7, 13/14), en fazla 30 gün, 21 yaş, 2 yıllık ehliyet, iptalde 2 gün kuralı.
  - Testler sabit bir tarihle çalışıyor, hangi gün çalıştırılırsa çalıştırılsın aynı sonucu veriyor.
  - Mockito, Java 25 uyarısı vermemesi için surefire'da javaagent olarak yükleniyor.
- [x] Adım 15: Integration testler
  - @SpringBootTest ile gerçek Spring uygulaması ve bellek içi H2 veritabanı üzerinde testler yazıldı.
  - ReservationRepositoryIT: çakışma sorgusu gerçek veritabanında test edildi (uç uca gelen tarihler, iptal edilen rezervasyonlar).
  - ReservationFlowIT: rezervasyon → teslim → geç iade → rapor akışı baştan sona test edildi.
  - SecurityIT: MockMvc ile giriş, rol bazlı erişim, dondurulmuş kullanıcı ve CSRF koruması test edildi.
  - ReservationWebIT: web formundan rezervasyon, çakışma hatası ve başkasının rezervasyonunu iptal edememe (IDOR) test edildi.
  - Her test @Transactional ile sonunda geri alınıyor, testler birbirini etkilemiyor.
  - Unit testler surefire (mvn test), integration testler failsafe (mvn verify) ile çalışıyor.
- [x] Adım 16: Selenium E2E testleri
  - Selenium ve headless Chrome ile uçtan uca testler yazıldı (*E2E.java).
  - Uygulama testte rastgele bir portta gerçekten başlatılıyor, ayrı bir bellek içi veritabanı kullanılıyor.
  - LoginE2E: giriş, yanlış şifre, çıkış, role göre menü, yetkisiz sayfa.
  - CustomerFlowE2E: kayıt → giriş → araç arama → fiyat hesaplama → rezervasyon → iptal (onay penceresi dahil).
  - AdminCarE2E: araç ekleme ve silme (onay penceresi dahil), hatalı fiyat uyarısı.
  - StaffFlowE2E: müşteri rezervasyonu → personel teslimi → iade → araç tekrar müsait.
  - Çalıştırma: mvn verify -Dit.test='*E2E'
  - Chrome'u görerek çalıştırma: mvn verify -Dit.test='*E2E' -Dheadless=false -DslowMotion=700
- [x] Adım 17: Jenkins pipeline
  - Jenkinsfile eklendi: Build → Unit Test → Integration Test → E2E Test.
  - Jenkins her 2 dakikada bir GitHub'ı kontrol ediyor (Poll SCM), yeni commit gelince pipeline otomatik başlıyor.
  - Her test aşamasının sonuçları Jenkins'te JUnit raporu olarak gösteriliyor.
  - Bir aşama başarısız olursa sonraki aşamalar çalışmıyor.
- [x] Adım 18: Yerel deploy
  - Jenkinsfile'a Deploy aşaması eklendi: Build → Unit Test → Integration Test → E2E Test → Deploy.
  - Bütün testler geçerse jar dosyası Jenkins'e arşivleniyor ve scripts/deploy.sh ile yerel bilgisayarda 9090 portunda çalıştırılıyor.
  - Deploy betiği önce eski uygulamayı durduruyor, sonra yenisini başlatıp ana sayfadan 200 cevabı gelene kadar bekliyor.
  - Herhangi bir aşama başarısız olursa deploy yapılmıyor.
  - Başarısız pipeline senaryosu denendi: hatalı kod commit'lendiğinde Unit Test aşaması kırıldı, sonraki aşamalar ve deploy çalışmadı. Hata git revert ile geri alındı.
- [x] Adım 19: Genel AI test ajanı
  - Ollama ile yerel olarak çalışan qwen2.5:3b modeli kullanan bir AI test ajanı eklendi (src/test/java/com/rentix/agent).
  - Ajan docs/requirements.md'deki gereksinimleri ve mevcut testlerin adlarını okuyup LLM'den mevcut testlerde olmayan senaryolar istiyor.
  - Kurallara uymayan senaryolar (geçersiz adres, rol, durum kodu) çalıştırılmadan eleniyor.
  - Senaryolar ayrı bir bellek içi veritabanıyla başlatılan uygulamada gerçek HTTP istekleriyle çalıştırılıyor.
  - Kalan senaryolar için LLM'den hata analizi, sonunda da sonuç özeti isteniyor.
  - Rapor target/ai-agent/report.md'ye, bütün promptlar ve yanıtlar target/ai-agent/llm-log.md'ye yazılıyor.
  - Çalıştırma: mvn verify -DskipUnitTests=true -Dit.test=GeneralTestAgent
  - İlk çalıştırmada ajan, geçmiş tarihle araç detay sayfasının test edilmediğini işaret etti (docs/ai-raporlar).
- [x] Adım 20: AI ajanının işaret ettiği hatanın düzeltilmesi
  - Ajanın senaryosu incelenirken araç detayındaki fiyat hesabının geçmiş tarihi kabul ettiği görüldü.
  - Araç detay sayfası artık geçmiş tarih için fiyat hesaplamıyor ve "Geçmiş bir tarih için rezervasyon yapılamaz." mesajını gösteriyor.
  - ReservationWebIT'e geçmiş ve gelecek tarih için iki integration testi eklendi.
- [x] Adım 21: AI ajanının iyileştirilmesi ve Jenkins'e AI Agent Test aşaması
  - Jenkinsfile'a E2E Test ile Deploy arasına AI Agent Test aşaması eklendi: Build → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy.
  - Ajan artık 4 alan için (KAYIT, REZERVASYON, FILTRE, ERISIM) ayrı ayrı 2'şer senaryo istiyor. Küçük model (qwen2.5:3b) tek büyük görevde senaryoları tek konuya yığıyor ve yanlış beklentileri kopyalıyordu.
  - LLM'in beklentileri kontrol ediliyor: tekrar eden senaryolar ve geçersiz adresler eleniyor, erişim kurallarıyla çelişen beklentiler gereksinimlerdeki erişim tablosuna göre düzeltiliyor, beklenen metin sadece "Sayfa mesajları" listesinden olabiliyor.
  - Beklentisi erişim kurallarından gelen senaryo kalırsa HATA: AI aşaması kırılır, deploy yapılmaz.
  - Beklentisini LLM'in yazdığı senaryo kalırsa BULGU: build sarı (UNSTABLE) olur, deploy devam eder, senaryo raporda incelenmek üzere işaretlenir.
  - Her LLM çağrısına süre ve token sınırı kondu. Bir deneme başarısız olursa o alan bir kez daha, elenme nedenleri söylenerek deneniyor.
  - Ajanın senaryo çalıştırıcısı istekleri tarayıcı gibi (Accept: text/html) gönderiyor. Önceden hata sayfaları HTML yerine JSON olarak geliyordu.
  - Rapor (report.md) ve bütün promptlar ile LLM yanıtları (llm-log.md) her build'de Jenkins'e arşivleniyor.
- [x] Adım 22: Güvenlik Test Ajanı (bonus)
  - SecurityTestAgent eklendi. LLM XSS ve SQL enjeksiyonu girdileri üretiyor, ajan bunları 4 noktada deniyor: arama kutusu (yansıyan XSS), kayıt formu + admin kullanıcı listesi (saklanan XSS), giriş formu ve arama kutusu (SQL enjeksiyonu).
  - Sonucun güvenli olup olmadığına kod karar veriyor: 500 hatası olmamalı, girdi sayfada kaçışsız görünmemeli, girdi ile giriş yapılamamalı. Açık bulunursa aşama kırılır ve deploy yapılmaz.
  - LLM ayrıca yapılandırma dosyalarını (application.properties, SecurityConfig, DataInitializer) inceleyip güvenlik risklerini raporluyor. Bu kısım öneri niteliğinde, pipeline'ı etkilemiyor.
  - Jenkinsfile'a AI Agent Test ile Deploy arasına AI Security Test aşaması eklendi.
  - İlk çalıştırmada 16 saldırı denemesinin hepsi güvenli çıktı. Yapılandırma incelemesi H2 konsolunun deploy edilen uygulamada herkese açık olduğunu YÜKSEK risk olarak buldu (docs/ai-raporlar/guvenlik-ilk-rapor.md).
- [x] Adım 23: Güvenlik ajanının bulduğu riskin düzeltilmesi
  - Güvenlik ajanı H2 veritabanı konsolunun deploy edilen uygulamada giriş yapmadan açılabildiğini buldu.
  - Önce SecurityIT'e iki test eklendi ve testlerin kaldığı görüldü: giriş yapmamış kullanıcı ve müşteri H2 konsoluna ulaşabiliyordu.
  - H2 konsolu varsayılan olarak kapatıldı (spring.h2.console.enabled=false) ve SecurityConfig'te sadece ADMIN'e açıldı. Testler geçti.
  - Geliştirme sırasında konsolu açmak için: mvn spring-boot:run -Dspring-boot.run.arguments=--spring.h2.console.enabled=true