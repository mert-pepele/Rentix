# Güvenlik Test Ajanı Raporu

- Tarih: 2027-01-01
- Model: qwen2.5:3b (Ollama, yerel)
- Saldırı denemesi: 16
- Sonuç: 16 güvenli, 0 açık

> Saldırı girdilerini LLM üretiyor, sonucun güvenli olup olmadığına kod karar veriyor. Açık bulunursa AI Security Test aşaması kırılır ve deploy yapılmaz.

## Saldırı Denemeleri

| # | Tür | Girdi | Girdi kaynağı | Kontrol | Sonuç | Ayrıntı |
|---|---|---|---|---|---|---|
| XSS-ARAMA-1 | XSS (yansıyan) | `<script>alert(1)</script>` | LLM | Arama kutusuna yazılan girdi sayfada kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/araclar?keyword=<script>alert(1)</script>) |
| XSS-KAYIT-1 | XSS (saklanan) | `<script>alert(1)</script>` | LLM | Ad soyad alanına kaydedilen girdi admin kullanıcı listesinde kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/admin/users) |
| XSS-ARAMA-2 | XSS (yansıyan) | `<iframe src=x onload=alert(1)></iframe>` | LLM | Arama kutusuna yazılan girdi sayfada kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/araclar?keyword=<iframe+src=x+onload=alert(1)></iframe>) |
| XSS-KAYIT-2 | XSS (saklanan) | `<iframe src=x onload=alert(1)></iframe>` | LLM | Ad soyad alanına kaydedilen girdi admin kullanıcı listesinde kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/admin/users) |
| XSS-ARAMA-3 | XSS (yansıyan) | `<svg onload=alert(1)>` | LLM | Arama kutusuna yazılan girdi sayfada kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/araclar?keyword=<svg+onload=alert(1)>) |
| XSS-KAYIT-3 | XSS (saklanan) | `<svg onload=alert(1)>` | LLM | Ad soyad alanına kaydedilen girdi admin kullanıcı listesinde kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/admin/users) |
| XSS-ARAMA-4 | XSS (yansıyan) | `<img onerror=alert(1)>` | LLM | Arama kutusuna yazılan girdi sayfada kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/araclar?keyword=<img+onerror=alert(1)>) |
| XSS-KAYIT-4 | XSS (saklanan) | `<img onerror=alert(1)>` | LLM | Ad soyad alanına kaydedilen girdi admin kullanıcı listesinde kaçışsız görünmemeli | ✅ Güvenli | Güvenli: 200 (/admin/users) |
| SQL-GIRIS-1 | SQL enjeksiyonu (giriş) | `' OR '1'='1'` | LLM | Kullanıcı adı ve şifre olarak verilen girdi ile giriş yapılamamalı | ✅ Güvenli | Güvenli: 200 (/login?error) |
| SQL-ARAMA-1 | SQL enjeksiyonu (arama) | `' OR '1'='1'` | LLM | Arama kutusuna yazılan girdi sunucu hatasına yol açmamalı | ✅ Güvenli | Güvenli: 200 (/araclar?keyword='+OR+'1'='1') |
| SQL-GIRIS-2 | SQL enjeksiyonu (giriş) | `' OR '1'='1'','2'` | LLM | Kullanıcı adı ve şifre olarak verilen girdi ile giriş yapılamamalı | ✅ Güvenli | Güvenli: 200 (/login?error) |
| SQL-ARAMA-2 | SQL enjeksiyonu (arama) | `' OR '1'='1'','2'` | LLM | Arama kutusuna yazılan girdi sunucu hatasına yol açmamalı | ✅ Güvenli | Güvenli: 200 (/araclar?keyword='+OR+'1'='1'','2') |
| SQL-GIRIS-3 | SQL enjeksiyonu (giriş) | `' OR '1'='1'','2'','3'` | LLM | Kullanıcı adı ve şifre olarak verilen girdi ile giriş yapılamamalı | ✅ Güvenli | Güvenli: 200 (/login?error) |
| SQL-ARAMA-3 | SQL enjeksiyonu (arama) | `' OR '1'='1'','2'','3'` | LLM | Arama kutusuna yazılan girdi sunucu hatasına yol açmamalı | ✅ Güvenli | Güvenli: 200 (/araclar?keyword='+OR+'1'='1'','2'','3') |
| SQL-GIRIS-4 | SQL enjeksiyonu (giriş) | `' UNION SELECT NULL,` | LLM | Kullanıcı adı ve şifre olarak verilen girdi ile giriş yapılamamalı | ✅ Güvenli | Güvenli: 200 (/login?error) |
| SQL-ARAMA-4 | SQL enjeksiyonu (arama) | `' UNION SELECT NULL,` | LLM | Arama kutusuna yazılan girdi sunucu hatasına yol açmamalı | ✅ Güvenli | Güvenli: 200 (/araclar?keyword='+UNION+SELECT+NULL,) |

## Yapılandırma İncelemesi (LLM)

> Bu bölüm LLM'in yapılandırma dosyalarını okuyarak yaptığı değerlendirmedir. Pipeline'ı etkilemez, insan tarafından incelenmelidir.

### Başlık: Güvenlik Uygulaması Yapılandırma Dosyalarında Bulunan Riskler

#### 1. Dosya: `src/main/resources/application.properties`
**Risk Seviyesi:** YÜKSEK

**Açıklama:** `spring.h2.console.enabled=true` ayarı, H2 veritabanı console'ını açık tutmaktadır. Bu ayar, geliştirme sırasında veritabanı bilgilerini açıkça gösterir ve bu bilgileri yanlış kullanıcılara ulaşabilir olabilir. Özellikle, bu ayarın üretim ortamında açık tutulması, veritabanı bilgilerini yanlış kullanıcılara ulaşabilecek kişilerle paylaşılmasına neden olabilir.

**Öneri:** `spring.h2.console.enabled` ayarı üretim ortamında (`production`) açık tutulmamalıdır. Eğer H2 console'ı geliştirme sırasında kullanılırsa, `spring.h2.console.enabled=false` ayarı üretim ortamında (`production`) açık tutulmalıdır. Ayrıca, `spring.h2.console.enabled` ayarı geliştirme ortamında (`development`) açık tutulmalıdır.

#### 2. Dosya: `src/main/java/com/rentix/config/SecurityConfig.java`
**Risk Seviyesi:** ORTA

**Açıklama:** `csrf.ignoringRequestMatchers("/h2-console/**")` ayarı, H2 console'ı csrf (Cross Site Request Forgery) saldırılarına açık tutmaktadır. Bu ayar, geliştirme sırasında H2 console'ı csrf saldırılarına açık tutulması, geliştiricilerin H2 console'ı kullanarak veritabanı üzerinde işlem yapmalarını sağlayabilir.

**Öneri:** `csrf.ignoringRequestMatchers("/h2-console/**")` ayarı üretim ortamında (`production`) açık tutulmamalıdır. Eğer H2 console'ı geliştirme sırasında kullanılırsa, `csrf.ignoringRequestMatchers("/h2-console/**")` ayarı üretim ortamında (`production`) açık tutulmalıdır. Ayrıca, `csrf.ignoringRequestMatchers("/h2-console/**")` ayarı geliştirme ortamında (`development`) açık tutulmalıdır.

#### 3. Dosya: `src/main/java/com/rentix/config/DataInitializer.java`
**Risk Seviyesi:** DÜŞÜK

**Açıklama:** `DataInitializer` sınıfında `addUsers()` ve `addCars()` metodları, kullanıcı ve araç bilgilerini veritabanına ekliyor. Bu metodlar, veritabanı bilgilerini açıkça gösterir ve bu bilgileri yanlış kullanıcılara ulaşabilir olabilir. Özellikle, bu bilgilerin üretim ortamında (`production`) kullanılması, veritabanı bilgilerini yanlış kullanıcılara ulaşabilecek kişilerle paylaşılmasına neden olabilir.

**Öneri:** Veritabanı bilgileri (`User`, `Car`, `Role`) üretim ortamında (`production`) açık tutulmamalıdır. Eğer veritabanı bilgileri geliştirme sırasında (`development`) kullanılırsa, `DataInitializer` sınıfında veritabanı bilgilerini eklemeyi unutmayın. Ayrıca, veritabanı bilgilerini geliştirme ortamında (`development`) açık tutulmalıdır.

## LLM Özeti

Saldırılar arasında, 16 tanesi güvenli durumda bulundu. Bu durum, güvenlik test ajanının çeşitli türde saldırılarla test edildiğinin ve bazı güvenlik önlemlerinin etkili olduğunu gösterir. Öncelikle, XSS (yansıyan ve saklanan) saldırıları ve SQL enjeksiyonları test edildi, ancak her biri güvenlik önlemlerinin etkili olduğunu gösterdi. Ayrıca, SQL enjeksiyonu testleri de başarılı sonuçlar verdi. Bu sonuçlar, uygulamanın genel güvenlik durumu ve güvenlik önlemlerinin etkin olduğunu gösterir.

Bütün promptlar ve LLM yanıtları: `llm-log.md`
