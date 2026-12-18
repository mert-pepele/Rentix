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
