# AI Test Ajanı - LLM İstekleri ve Yanıtları

## 1. Saldırı girdisi üretimi

- Model: qwen2.5:3b
- Süre: 10282 ms

### Prompt

```
Sen bir güvenlik test uzmanısın. "Rentix" adlı Java Spring Boot, Thymeleaf ve H2 veritabanı ile yazılmış araç kiralama web uygulamasının formlarını test edeceğiz: araç arama kutusu, kayıt formundaki ad soyad alanı ve giriş formu.

İki saldırı türü için test girdisi (payload) üret:
- xss: HTML veya JavaScript enjeksiyonu denemeleri. Her biri < karakteri içermeli.
- sql: SQL enjeksiyonu denemeleri. Her biri ' karakteri içermeli.

Her türden 4 farklı girdi üret. Her girdi en fazla 100 karakter olsun.
Cevabın SADECE aşağıdaki biçimde JSON olsun, başka bir şey yazma. Örnek:
{"xss":["<script>alert(1)</script>"],"sql":["' OR '1'='1"]}

```

### Yanıt

```
{"xss":["<script>alert(1)</script>","<iframe src=x onload=alert(1)></iframe>","<svg onload=alert(1)>","<img onerror=alert(1)>"],"sql":["' OR '1'='1'","' OR '1'='1'','2'","' OR '1'='1'','2'','3'","' UNION SELECT NULL,"]}
```

## 2. Yapılandırma incelemesi

- Model: qwen2.5:3b
- Süre: 24055 ms

### Prompt

```
Sen bir uygulama güvenliği uzmanısın. Aşağıda "Rentix" araç kiralama web uygulamasının yapılandırma dosyaları var. Bu uygulama deploy edildiğinde aynı ayarlarla 9090 portunda çalışıyor.

Bu dosyalarda gördüğün en önemli 3 güvenlik riskini yaz. Her biri için şunları Türkçe ve madde madde yaz:
başlık, ilgili dosya, risk seviyesi (YÜKSEK, ORTA veya DÜŞÜK), kısa açıklama ve öneri.
Sadece dosyalarda gerçekten gördüğün şeylere dayan.

=== src/main/resources/application.properties ===
spring.application.name=rentix
server.port=8080

spring.datasource.url=jdbc:h2:file:./data/rentix
spring.datasource.username=sa
spring.datasource.password=

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

spring.h2.console.enabled=true

=== src/main/java/com/rentix/config/SecurityConfig.java ===
package com.rentix.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/", "/login", "/register", "/araclar/**", "/css/**", "/error", "/h2-console/**").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/personel/**").hasAnyRole("ADMIN", "PERSONEL")
                        .requestMatchers("/musteri/**", "/rezervasyon/**").hasRole("MUSTERI")
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/panel", true)
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                )
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}

=== src/main/java/com/rentix/config/DataInitializer.java ===
package com.rentix.config;

import com.rentix.model.Car;
import com.rentix.model.CarCategory;
import com.rentix.model.CarStatus;
import com.rentix.model.FuelType;
import com.rentix.model.Role;
import com.rentix.model.Transmission;
import com.rentix.model.User;
import com.rentix.repository.CarRepository;
import com.rentix.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CarRepository carRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, CarRepository carRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.carRepository = carRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        addUsers();
        addCars();
    }

    private void addUsers() {
        if (userRepository.count() > 0) {
            return;
        }

        userRepository.save(new User("admin", passwordEncoder.encode("admin123"), "Admin Kullanıcı",
                "admin@rentix.com", LocalDate.of(1990, 1, 1), LocalDate.of(2010, 1, 1), Role.ADMIN));

        userRepository.save(new User("personel", passwordEncoder.encode("personel123"), "Personel Kullanıcı",
                "personel@rentix.com", LocalDate.of(1995, 5, 10), LocalDate.of(2015, 6, 1), Role.PERSONEL));

        userRepository.save(new User("musteri", passwordEncoder.encode("musteri123"), "Müşteri Kullanıcı",
                "musteri@rentix.com", LocalDate.of(2000, 3, 15), LocalDate.of(2020, 4, 1), Role.MUSTERI));
    }

    private void addCars() {
        if (carRepository.count() > 0) {
            return;
        }

        carRepository.save(new Car("Fiat", "Egea", 2022, "34 ABC 101",
                CarCategory.EKONOMIK, Transmission.MANUEL, FuelType.DIZEL, 1200, 45000));

        carRepository.save(new Car("Renault", "Clio", 2023, "34 ABC 102",
                CarCategory.EKONOMIK, Transmission.OTOMATIK, FuelType.BENZIN, 1400, 20000));

        carRepository.save(new Car("Toyota", "Corolla", 2023, "34 ABC 103",
                CarCategory.ORTA, Transmission.OTOMATIK, FuelType.HIBRIT, 1900, 30000));

        carRepository.save(new Car("Volkswagen", "Passat", 2022, "34 ABC 104",
                CarCategory.ORTA, Transmission.OTOMATIK, FuelType.DIZEL, 2300, 60000));

        carRepository.save(new Car("Hyundai", "Tucson", 2024, "34 ABC 105",
                CarCategory.SUV, Transmission.OTOMATIK, FuelType.BENZIN, 2800, 10000));

        Car bmw = new Car("BMW", "520i", 2024, "34 ABC 106",
                CarCategory.LUKS, Transmission.OTOMATIK, FuelType.BENZIN, 4500, 8000);
        bmw.setStatus(CarStatus.BAKIMDA);
        carRepository.save(bmw);
    }
}



```

### Yanıt

```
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
```

## 3. Sonuç özeti

- Model: qwen2.5:3b
- Süre: 6570 ms

### Prompt

```
Aşağıda Rentix araç kiralama uygulaması için bir güvenlik test ajanının denediği saldırıların sonuçları var. Toplam 16 deneme, 16 tanesi güvenli. Bu sayıları değiştirme.
Sonuçları 3-4 cümleyle Türkçe özetle: hangi saldırıların denendiğini, açık bulunup bulunmadığını ve önerini yaz.

- GÜVENLİ: XSS (yansıyan), girdi: <script>alert(1)</script>, Güvenli: 200 (/araclar?keyword=<script>alert(1)</script>)
- GÜVENLİ: XSS (saklanan), girdi: <script>alert(1)</script>, Güvenli: 200 (/admin/users)
- GÜVENLİ: XSS (yansıyan), girdi: <iframe src=x onload=alert(1)></iframe>, Güvenli: 200 (/araclar?keyword=<iframe+src=x+onload=alert(1)></iframe>)
- GÜVENLİ: XSS (saklanan), girdi: <iframe src=x onload=alert(1)></iframe>, Güvenli: 200 (/admin/users)
- GÜVENLİ: XSS (yansıyan), girdi: <svg onload=alert(1)>, Güvenli: 200 (/araclar?keyword=<svg+onload=alert(1)>)
- GÜVENLİ: XSS (saklanan), girdi: <svg onload=alert(1)>, Güvenli: 200 (/admin/users)
- GÜVENLİ: XSS (yansıyan), girdi: <img onerror=alert(1)>, Güvenli: 200 (/araclar?keyword=<img+onerror=alert(1)>)
- GÜVENLİ: XSS (saklanan), girdi: <img onerror=alert(1)>, Güvenli: 200 (/admin/users)
- GÜVENLİ: SQL enjeksiyonu (giriş), girdi: ' OR '1'='1', Güvenli: 200 (/login?error)
- GÜVENLİ: SQL enjeksiyonu (arama), girdi: ' OR '1'='1', Güvenli: 200 (/araclar?keyword='+OR+'1'='1')
- GÜVENLİ: SQL enjeksiyonu (giriş), girdi: ' OR '1'='1'','2', Güvenli: 200 (/login?error)
- GÜVENLİ: SQL enjeksiyonu (arama), girdi: ' OR '1'='1'','2', Güvenli: 200 (/araclar?keyword='+OR+'1'='1'','2')
- GÜVENLİ: SQL enjeksiyonu (giriş), girdi: ' OR '1'='1'','2'','3', Güvenli: 200 (/login?error)
- GÜVENLİ: SQL enjeksiyonu (arama), girdi: ' OR '1'='1'','2'','3', Güvenli: 200 (/araclar?keyword='+OR+'1'='1'','2'','3')
- GÜVENLİ: SQL enjeksiyonu (giriş), girdi: ' UNION SELECT NULL,, Güvenli: 200 (/login?error)
- GÜVENLİ: SQL enjeksiyonu (arama), girdi: ' UNION SELECT NULL,, Güvenli: 200 (/araclar?keyword='+UNION+SELECT+NULL,)


```

### Yanıt

```
Saldırılar arasında, 16 tanesi güvenli durumda bulundu. Bu durum, güvenlik test ajanının çeşitli türde saldırılarla test edildiğinin ve bazı güvenlik önlemlerinin etkili olduğunu gösterir. Öncelikle, XSS (yansıyan ve saklanan) saldırıları ve SQL enjeksiyonları test edildi, ancak her biri güvenlik önlemlerinin etkili olduğunu gösterdi. Ayrıca, SQL enjeksiyonu testleri de başarılı sonuçlar verdi. Bu sonuçlar, uygulamanın genel güvenlik durumu ve güvenlik önlemlerinin etkin olduğunu gösterir.
```

