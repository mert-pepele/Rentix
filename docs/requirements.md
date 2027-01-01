# Rentix Gereksinimleri

Rentix bir araç kiralama web uygulamasıdır. Bu doküman uygulamanın rollerini, modüllerini, iş kurallarını ve sayfa mesajlarını listeler.

## Roller ve test kullanıcıları

| Rol | Kullanıcı adı | Şifre |
|---|---|---|
| ADMIN | admin | admin123 |
| PERSONEL | personel | personel123 |
| MUSTERI | musteri | musteri123 |
| ANONIM | (giriş yapmamış kullanıcı) | - |

## Erişim kuralları

| Adres | Kimler erişebilir |
|---|---|
| /, /login, /register, /araclar, /araclar/{id} | Herkes (ANONIM dahil) |
| /panel, /profil | Giriş yapmış herkes |
| /admin, /admin/users, /admin/cars, /admin/rapor | Sadece ADMIN |
| /personel | ADMIN ve PERSONEL |
| /musteri, /rezervasyon/listem, POST /rezervasyon | Sadece MUSTERI |

- Giriş yapmamış kullanıcı korumalı bir sayfaya girmeye çalışırsa giriş sayfasına yönlendirilir. Son sayfa 200 döner ve "Giriş Yap" yazar.
- Giriş yapmış ama yetkisi olmayan kullanıcı 403 alır ve "Bu sayfaya erişim yetkiniz yok." mesajını görür.

## Örnek veriler

| id | Araç | Kategori | Günlük fiyat | Durum |
|---|---|---|---|---|
| 1 | Fiat Egea | EKONOMIK | 1200 | MUSAIT |
| 2 | Renault Clio | EKONOMIK | 1400 | MUSAIT |
| 3 | Toyota Corolla | ORTA | 1900 | MUSAIT |
| 4 | Volkswagen Passat | ORTA | 2300 | MUSAIT |
| 5 | Hyundai Tucson | SUV | 2800 | MUSAIT |
| 6 | BMW 520i | LUKS | 4500 | BAKIMDA |

## Modül 1: Kullanıcı

- Kayıt (POST /register) alanları: fullName, email, username, password, passwordConfirm, birthDate, licenseDate.
- Kullanıcı adı ve ad soyad boş olamaz.
- Kullanıcı adı benzersiz olmalı.
- Şifre en az 6 karakter olmalı ve tekrarıyla aynı olmalı.
- Kullanıcı en az 21 yaşında olmalı.
- Ehliyet en az 2 yıllık olmalı.
- Kayıt olan kullanıcının rolü MUSTERI olur.

## Modül 2: Araç

- Araç listesi (GET /araclar) filtreleri: keyword (marka veya model), category (EKONOMIK, ORTA, SUV, LUKS), transmission (MANUEL, OTOMATIK), fuelType (BENZIN, DIZEL, HIBRIT, ELEKTRIK), minPrice, maxPrice, onlyAvailable (true/false).
- Fiyat negatif olamaz.
- En düşük fiyat en yüksek fiyattan büyük olamaz.
- Sonuç sayısı "X araç bulundu" şeklinde gösterilir.

## Modül 3: Rezervasyon

- Araç detay sayfası (GET /araclar/{id}) parametreleri: startDate, endDate, fullInsurance, childSeat. Tarihler verilirse fiyat hesaplanır.
- Rezervasyon (POST /rezervasyon) alanları: carId, startDate, endDate, fullInsurance, childSeat.
- Gün sayısı en az 1, en fazla 30 olmalı.
- 7-13 gün %10, 14 gün ve üstü %15 indirim uygulanır.
- Tam sigorta günlük 250 TL, çocuk koltuğu günlük 100 TL.
- Geçmiş tarihe rezervasyon yapılamaz.
- Bakımdaki araç kiralanamaz.
- Aynı araç çakışan tarihlere iki kez kiralanamaz. Bir rezervasyonun bitiş günü, diğerinin başlangıç günü olabilir.
- Başlangıca 2 gün veya daha fazla varsa iptalde tam, daha az kaldıysa %50 iade yapılır.

## Modül 4: Teslim ve iade

- Personel REZERVE durumundaki rezervasyonu başlangıç tarihinden itibaren teslim edebilir.
- İade kilometresi teslim kilometresinden küçük olamaz.
- Geç teslimde geciken her gün için günlük fiyatın 1,5 katı ceza alınır.
- Admin raporunda doluluk oranı, toplam gelir ve en çok kiralanan araçlar gösterilir.

## Sayfa mesajları

- Giriş Yap
- Bu sayfaya erişim yetkiniz yok.
- Kayıt başarılı. Şimdi giriş yapabilirsiniz.
- Kullanıcı adı ve ad soyad boş olamaz.
- Bu kullanıcı adı zaten alınmış.
- Şifre en az 6 karakter olmalı.
- Şifreler eşleşmiyor.
- Doğum tarihi ve ehliyet tarihi zorunludur.
- Araç kiralamak için en az 21 yaşında olmalısınız.
- Ehliyetiniz en az 2 yıllık olmalı.
- Fiyat negatif olamaz.
- En düşük fiyat en yüksek fiyattan büyük olamaz.
- araç bulundu
- Rezervasyon oluşturuldu.
- Araç seçilen tarihlerde dolu.
- Bakımdaki bir araç kiralanamaz.
- Geçmiş bir tarih için rezervasyon yapılamaz.
- Bitiş tarihi başlangıç tarihinden sonra olmalı.
- En fazla 30 günlük kiralama yapılabilir.
- Başlangıç ve bitiş tarihi seçilmelidir.
- Admin Paneli
- Personel Paneli
- Müşteri Paneli
- Rezervasyonlarım
- Rapor