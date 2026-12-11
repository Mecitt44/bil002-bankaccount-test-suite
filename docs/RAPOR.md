# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** MAJD HASAN ALI ALI  
**Öğrenci No:** 24010903105  
**Tarih:** 18 Aralık 2026  
**Kısım 1 Repo URL (BankAccount):** https://github.com/Mecitt44/bil002-bankaccount-test-suite  
**Kısım 2 Repo URL (Selenium + Cucumber):** https://github.com/Mecitt44/bil002-selenium-cucumber

> Bu rapor BYS üzerinden teslim edilir (son tarih: **18 Aralık 2026 Cuma**). Bölüm 1–10 **Kısım 1**'i,
> en sondaki **Kısım 2** başlığı Selenium/Cucumber çalışmasını kapsar.

## Özet

| Gösterge | Değer |
|---|---|
| Etiketsiz (geçmesi zorunlu) testler | **107 / 107 yeşil** (`mvn test -DexcludedGroups=hata`) |
| Hatayı yakalayan testler (`@Tag("hata")` / `@hata`) | **43 test / senaryo, 43'ü kırmızı** |
| Bulunan hata | **16** (4 Kritik, 4 Yüksek, 7 Orta, 1 Düşük) |
| `service` paketi dal kapsamı | **%98,1** (51/52), satır kapsamı **%100** |
| BDD | 6 feature dosyası (örnek hariç), 42 senaryo |
| Postman | 35 istek, 55 doğrulama |
| Performans | JMeter: 50 kullanıcı × 60 sn yatırma, 20 kullanıcı × 30 sn transfer |

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları

Araçlar: **Checkstyle** (`mvn checkstyle:check`, projedeki `checkstyle.xml`), **SpotBugs 4.8**
(`mvn com.github.spotbugs:spotbugs-maven-plugin:spotbugs`, effort=Max, threshold=Low) ve gereksinim belgesine
karşı **manuel kod incelemesi** (`AccountService`, `TransactionService`, controller'lar, model).

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | Checkstyle | — | 0 ihlal | — | Üretim ve test kodu stil kurallarına uyuyor; CI'daki Checkstyle adımı yeşil. |
| 2 | SpotBugs | `AccountService.java:172` | `ICAST_IDIV_CAST_TO_DOUBLE` — tam sayı bölmesinin sonucu `double`'a çevriliyor | Yüksek | `balance.longValue() * annualRate / 100 / 12` ifadesi kuruşu atıyor ve tam sayı bölmesi yapıyor → **H-12** (faiz yanlış). Çalıştırmadan bulunan tek hata. |
| 3 | Kod inceleme | `AccountService.createAccount` | `initialBalance < 0` kontrolü yok | Orta | R-1.4 → **H-01** |
| 4 | Kod inceleme | `AccountService.deposit` | `amount < 0` kullanılmış, `amount <= 0` olmalı | Orta | R-2.2 → **H-02** |
| 5 | Kod inceleme | `TransactionService.record` | Her kayıt `SUCCESS` ile yazılıyor; reddedilen işlemde kayıt hiç oluşturulmuyor | Düşük | R-2.7, R-3.8 → **H-03** |
| 6 | Kod inceleme | `AccountService.withdraw` | `requireActive()` çağrısı yok | Yüksek | R-3.3 → **H-04** |
| 7 | Kod inceleme | `AccountService.ensureSufficientBalance` | `amount >= balance` → tam bakiye reddediliyor | Orta | R-3.4 → **H-05** |
| 8 | Kod inceleme | `AccountService.checkDailyWithdrawalLimit` | PREMIUM dalında `>=`, STANDARD dalında `>` — tutarsız sınır | Orta | §3 → **H-06** |
| 9 | Kod inceleme | `TransactionService.getDailyWithdrawalTotal` | Tarih filtresi yok, tüm zamanların çekimleri toplanıyor | Yüksek | G-6, §3 → **H-07** |
| 10 | Kod inceleme | `AccountService.validateTransferParties` | Yalnızca kaynak durumu kontrol ediliyor; hedef durumu ve `from == to` kontrolü yok | Yüksek | R-4.3, R-4.4 → **H-08**, **H-09** |
| 11 | Kod inceleme | `AccountService.freezeAccount` | Yalnızca CLOSED kontrol ediliyor; FROZEN → FROZEN kabul ediliyor | Orta | R-5.1 → **H-10** |
| 12 | Kod inceleme | `AccountService.closeAccount` | Bakiye = 0 kontrolü yok | Kritik | R-7.2 → **H-11** |
| 13 | Kod inceleme | `Account.accountNumber`, `generateAccountNumber()` | `unique` kısıtı yok, çakışma kontrolü yok | Yüksek | R-1.5 → **H-13** |
| 14 | Kod inceleme | `AccountController.getAccount` | Bulunamayınca `ResponseEntity.ok(null)` | Orta | R-10.2 → **H-14** |
| 15 | Kod inceleme | `Account` (entity), servis metotları | `@Version` / satır kilidi yok; oku-değiştir-yaz yarışına açık | Kritik | G-5 → **H-15**, **H-16** (yük altında doğrulandı) |

> Statik bulgular yalnızca **şüphe** olarak ele alındı; her biri aşağıdaki bölümlerde dinamik bir testle kanıtlandıktan
> sonra Bölüm 9'a eklendi.

---

## 2. Kara Kutu Test Vakaları

Testler yalnızca `docs/GEREKSINIMLER.md` kullanılarak tasarlandı. Konum: `src/test/java/tr/edu/sakarya/bil002/blackbox/`.
Her testte yeni bir hesap açılır (testler aynı bellek içi veritabanını paylaşır). Test ID'leri `@DisplayName` içinde de yer alır.

Sınıflar: `AccountServiceBlackBoxTest` (iskeletteki 20 metot), `HesapAcmaBlackBoxTest`, `ParaCekmeBlackBoxTest`,
`DurumGecisBlackBoxTest`, `FaizVeIslemKaydiBlackBoxTest` — toplam **70 test çalıştırması** (parametreli testler dahil).

### 2.1 Denklik Sınıfı Tablosu

**Değişkenler ve sınıflar**

| Değişken | Geçerli sınıflar | Geçersiz sınıflar |
|---|---|---|
| `ownerName` | boş olmayan metin | `null`, `""`, yalnızca boşluk (R-1.1) |
| `accountType` | `"STANDARD"`, `"PREMIUM"` | `null`, `""`, küçük harf, başka değer, baş boşluklu (R-1.2) |
| `initialBalance` | `null` (→ 0), `≥ 0` | `< 0` (R-1.4) |
| `amount` (yatırma) | `0 < amount ≤ limit` | `= 0`, `< 0` (R-2.2), `> limit` (R-2.4) |
| `amount` (çekme) | `0 < amount ≤ bakiye` ve günlük limit içinde | `≤ 0` (R-3.2), `> bakiye` (R-3.4), limit dışı (R-3.5) |
| hesap durumu | ACTIVE | FROZEN, CLOSED (R-2.3, R-3.3, R-8.1) |
| hesap varlığı | mevcut | mevcut değil (R-2.1, R-3.1) |

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç | Test metodu |
|---|---|---|---|---|---|
| EP-01 | STANDARD, bakiye 1000, yatır 500 | bakiye 1500 | 1500 | ✓ | `AccountServiceBlackBoxTest.deposit_gecerliMiktar_basarili` |
| EP-02 | yatır 0 | 400 / `IllegalArgumentException`, bakiye 1000 | kabul edildi | ✗ **H-02** | `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` |
| EP-03 | yatır −100 | reddedilir | reddedildi | ✓ | `AccountServiceBlackBoxTest.deposit_negatifMiktar_reddedilmeli` |
| EP-04 | FROZEN hesaba yatır 100 | 409, bakiye değişmez | 409 | ✓ | `AccountServiceBlackBoxTest.deposit_dondurulmusHesap_reddedilmeli` |
| EP-05 | CLOSED hesaba yatır 100 | 409 | 409 | ✓ | `AccountServiceBlackBoxTest.deposit_kapaliHesap_reddedilmeli` |
| EP-06 | ("Ayşe Yılmaz", STANDARD, 1000) | ACTIVE, 10 haneli no | ✓ | ✓ | `HesapAcmaBlackBoxTest.createAccount_gecerliGirdi_aktifHesapOlusur` |
| EP-07 | ad = null / "" / "   " / "\t" | 400 | 400 | ✓ | `HesapAcmaBlackBoxTest.createAccount_gecersizAd_reddedilmeli` (4 değer) |
| EP-08 | tür = null / "" / standard / Premium / GOLD / " STANDARD" | 400 | 400 | ✓ | `HesapAcmaBlackBoxTest.createAccount_gecersizTur_reddedilmeli` (6 değer) |
| EP-09 | initialBalance = null | bakiye 0.0 | 0.0 | ✓ | `HesapAcmaBlackBoxTest.createAccount_nullBakiye_sifirKabulEdilir` |
| EP-10 | hesap açılışı | işlem kaydı yok (R-1.7) | yok | ✓ | `HesapAcmaBlackBoxTest.createAccount_islemKaydiOlusmaz` |
| EP-11 | bakiye 1000, çek 400 | bakiye 600 | 600 | ✓ | `ParaCekmeBlackBoxTest.withdraw_gecerliMiktar_basarili` |
| EP-12 | çek 0 / −50 | 400 | 400 | ✓ | `ParaCekmeBlackBoxTest.withdraw_sifirVeNegatif_reddedilmeli` |
| EP-13 | FROZEN hesaptan çek 100 | 409, bakiye 1000 | **çekildi, bakiye 900** | ✗ **H-04** | `ParaCekmeBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` |
| EP-14 | CLOSED hesaptan çek 10 | 409 (durum hatası) | 422 (yetersiz bakiye) | ✗ **H-04** | `ParaCekmeBlackBoxTest.withdraw_kapaliHesap_durumHatasiIleReddedilmeli` |
| EP-15 | olmayan hesaptan çek | 404 | 404 | ✓ | `ParaCekmeBlackBoxTest.withdraw_olmayanHesap_bulunamadi` |

### 2.2 Sınır Değer Analizi Tablosu

| Test ID | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---|---|---|---|---|---|---|
| BVA-01 | yatırma tutarı | alt sınır 0 (dahil değil) | 0,00 | red | kabul | ✗ **H-02** |
| BVA-02 | yatırma tutarı | alt sınır + 1 kuruş | 0,01 | kabul, bakiye 0,01 | ✓ | ✓ |
| BVA-03 | STANDARD yatırma | 10.000 (dahil) | 10.000,00 | kabul | ✓ | ✓ |
| BVA-04 | STANDARD yatırma | 10.000 + 1 kuruş | 10.000,01 | 422 | 422 | ✓ |
| BVA-10 | PREMIUM yatırma | 50.000 / 50.000,01 | 50.000,00 / 50.000,01 | kabul / 422 | ✓ / ✓ | ✓ |
| BVA-05 | çekim tutarı | = bakiye | 300 / 300 | kabul, bakiye 0 | **422 Yetersiz bakiye** | ✗ **H-05** |
| BVA-06 | çekim tutarı | bakiye + 1 kuruş | 300,01 / 300 | 422 | 422 | ✓ |
| BVA-07 | başlangıç bakiyesi | 0 (dahil) | 0,00 | kabul | ✓ | ✓ |
| BVA-08 | başlangıç bakiyesi | 0 − 1 kuruş | −0,01 | 400 | **201, hesap açıldı** | ✗ **H-01** |
| DT-L1/2 | STANDARD günlük çekim | 5.000 | 5.000,00 / 5.000,01 | kabul / 422 | ✓ / ✓ | ✓ |
| DT-L3/4 | STANDARD günlük çekim (önceki 3.000) | 5.000 | +2.000,00 / +2.000,01 | kabul / 422 | ✓ / ✓ | ✓ |
| DT-L5/6 | PREMIUM günlük çekim | 20.000 | 19.999,99 / 20.000,01 | kabul / 422 | ✓ / ✓ | ✓ |
| BVA-09 | PREMIUM günlük çekim | 20.000 (dahil) | 20.000,00 | kabul | **422 Limit aşıldı** | ✗ **H-06** |

Test metotları: `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri`, `deposit_birKurus_minimumGecerli`,
`deposit_standartMaksimum_10000TL`, `deposit_standartMaksimumuAsan_10000_01TL`, `withdraw_tamBakiye_cekilebilmeli`,
`withdraw_bakiyedenFazla_reddedilmeli`; `HesapAcmaBlackBoxTest.createAccount_sifirBakiye_kabulEdilir`,
`createAccount_negatifBakiye_reddedilmeli`; `ParaCekmeBlackBoxTest.withdraw_gunlukLimit_kararTablosu` (7 satır),
`withdraw_premiumGunlukLimitTam20000_kabulEdilmeli`, `deposit_premiumLimitSinirlari`.

### 2.3 Karar Tablosu

**a) Transfer kuralları (R-4.1 – R-4.6)**

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 | K8 |
|---|---|---|---|---|---|---|---|---|
| **Koşul:** tutar > 0 | E | E | E | E | E | E | E | H |
| kaynak ACTIVE | E | H | E | E | E | E | E | – |
| hedef ACTIVE | E | E | H (FROZEN) | H (CLOSED) | E | E | E | – |
| kaynak ≠ hedef | E | E | E | E | H | E | E | – |
| tutar ≤ kaynak bakiye | E (<) | E | E | E | E | H | E (=) | – |
| **Eylem:** transfer | ✓ | ✗ 409 | ✗ 409 | ✗ 409 | ✗ 400 | ✗ 422 | ✓ | ✗ 400 |
| Test ID | DT-K1 | DT-K2 | DT-K3 | DT-K4 | DT-K5 | WB-06 | WB-06 | WB-05 |
| Sonuç | ✓ | ✓ | ✗ **H-08** | ✗ **H-08** | ✗ **H-09** | ✓ | ✓ | ✓ |

Metotlar: `AccountServiceBlackBoxTest.transfer_ikisiDeAktif_basarili`, `transfer_kaynakDondurulmus_reddedilmeli`,
`transfer_hedefDondurulmus_reddedilmeli`, `transfer_hedefKapali_reddedilmeli`, `transfer_ayniHesap_reddedilmeli`; `transfer.feature` (Scenario Outline);
`AccountServiceWhiteBoxTest.transfer_bakiyeDallari`, `nullTutar_dallari`.

**b) Günlük çekim limiti (hesap türü × bugünkü toplam)** — `ParaCekmeBlackBoxTest.withdraw_gunlukLimit_kararTablosu`

| Koşul / Eylem | L1 | L2 | L3 | L4 | L5 | L6 | L7 | L8 | L9 |
|---|---|---|---|---|---|---|---|---|---|
| **Koşul:** tür | STD | STD | STD | STD | PRE | PRE | PRE | PRE | STD |
| bugünkü başarılı çekim + yeni | 5.000 | 5.000,01 | 3.000+2.000 | 3.000+2.000,01 | 19.999,99 | 20.000 | 20.000,01 | 15.000+5.000,01 | transfer 8.000 + 5.000 |
| **Eylem:** çekim | ✓ | ✗ 422 | ✓ | ✗ 422 | ✓ | ✓ | ✗ 422 | ✗ 422 | ✓ (R-4.8) |
| Sonuç | ✓ | ✓ | ✓ | ✓ | ✓ | ✗ **H-06** | ✓ | ✓ | ✓ |

### 2.4 Durum Geçiş Tablosu

§4.2'deki **11 satırın tamamı** test edildi (+ bakiyenin korunduğu kontrol edildi).

| Test ID | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---|---|---|---|---|---|
| ST-01 | ACTIVE | freezeAccount | FROZEN (bakiye korunur) | FROZEN | ✓ |
| ST-02 | ACTIVE | unfreezeAccount | reddedilir, ACTIVE | reddedildi | ✓ |
| ST-03 | ACTIVE (bakiye 0) | closeAccount | CLOSED | CLOSED | ✓ |
| ST-04 | ACTIVE (bakiye 500) | closeAccount | reddedilir, ACTIVE | **CLOSED** | ✗ **H-11** |
| ST-05 | FROZEN | freezeAccount | reddedilir | **kabul edildi** | ✗ **H-10** |
| ST-06 | FROZEN | unfreezeAccount | ACTIVE (bakiye korunur) | ACTIVE | ✓ |
| ST-07 | FROZEN (bakiye 0) | closeAccount | CLOSED | CLOSED | ✓ |
| ST-08 | FROZEN (bakiye 500) | closeAccount | reddedilir, FROZEN | **CLOSED** | ✗ **H-11** |
| ST-09 | CLOSED | freezeAccount | reddedilir | reddedildi | ✓ |
| ST-10 | CLOSED | unfreezeAccount | reddedilir | reddedildi | ✓ |
| ST-11 | CLOSED | closeAccount | reddedilir | reddedildi | ✓ |

Metotlar: `AccountServiceBlackBoxTest.hesap_aktiftenDonduruldu` (ST-01), `hesap_donduruldutanAktife` (ST-06),
`hesap_aktiftenKapali` (ST-03), `hesap_kapaliHesapYenidenAcilamaz` (ST-10), `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` (ST-07);
`DurumGecisBlackBoxTest.aktif_unfreeze_reddedilir` (ST-02), `aktif_bakiyeliKapatma_reddedilir` (ST-04),
`donmus_freeze_reddedilir` (ST-05), `donmus_bakiyeliKapatma_reddedilir` (ST-08), `kapali_freeze_reddedilir` (ST-09),
`kapali_close_reddedilir` (ST-11).

### 2.5 Faiz ve işlem kaydı (belge örnekleri)

| Test ID | Girdi | Beklenen (R-8.3) | Gerçekleşen | Sonuç |
|---|---|---|---|---|
| FZ-01 | STANDARD 12.000,00 | 12.030,00 | 12.030,00 | ✓ |
| FZ-02 | STANDARD 0,00 | 0,00 | 0,00 | ✓ |
| FZ-H1 | STANDARD 1.000,00 | 1.002,50 | **1.002,00** | ✗ **H-12** |
| FZ-H2 | PREMIUM 1.000,00 | 1.004,17 | **1.004,00** | ✗ **H-12** |
| FZ-H3 | PREMIUM 2.500,50 | 2.510,92 | **2.510,50** | ✗ **H-12** |
| FZ-04 | FROZEN hesaba faiz | 409 | 409 | ✓ |
| TX-01 | yatır 500, çek 200 | 2 kayıt, en yeni WITHDRAWAL, balanceAfter 1300/1500 | ✓ | ✓ |
| TX-02 | transfer 300 | iki hesapta TRANSFER/SUCCESS | ✓ | ✓ |
| TX-03 | reddedilen yatırma (limit) | DEPOSIT/FAILED kaydı | **kayıt yok** | ✗ **H-03** |
| TX-04 | reddedilen çekim (bakiye) | WITHDRAWAL/FAILED kaydı | **kayıt yok** | ✗ **H-03** |
| TX-05 | dondur + çöz | kayıt oluşmaz | ✓ | ✓ |

---

## 3. Beyaz Kutu Test Sonuçları

![JaCoCo service paketi](img/jacoco-service.png)

- **Branch Coverage (`service` paketi):** **%98,1** (51/52) — `AccountService` 48/48, `TransactionService` 3/4
- **Statement (satır) Coverage (`service` paketi):** **%100** (132/132)
- Ham veri: [`docs/kapsama/jacoco.csv`](kapsama/jacoco.csv) · genel görünüm: [`docs/img/jacoco-genel.png`](img/jacoco-genel.png)
- Kapsama, CI'daki gibi iki aşamalı çalıştırmanın toplamıdır (`-DexcludedGroups=hata` + `-Dgroups=hata`).

`AccountServiceWhiteBoxTest` kara kutu testlerinin dokunmadığı dalları hedefler:

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|---|---|---|---|
| `createAccount` | `ownerName == null \|\| isBlank()` (iki koşul) | `HesapAcmaBlackBoxTest.createAccount_gecersizAd_reddedilmeli` | ✓ |
| `createAccount` | `!STANDARD && !PREMIUM` | `HesapAcmaBlackBoxTest.createAccount_gecersizTur_reddedilmeli` | ✓ |
| `createAccount` | `initialBalance != null ? … : 0.0` | `createAccount_nullBakiye_sifirKabulEdilir` | ✓ |
| `deposit` | `amount == null` | `AccountServiceWhiteBoxTest.nullTutar_dallari` | ✓ |
| `deposit` | `amount < 0` | `deposit_negatifMiktar_reddedilmeli` | ✓ |
| `withdraw` | `amount == null \|\| amount <= 0` | `nullTutar_dallari`, `withdraw_sifirVeNegatif_reddedilmeli` | ✓ |
| `transfer` | `amount == null \|\| amount <= 0` | `nullTutar_dallari` | ✓ |
| `transfer` | `source.getBalance() < amount` (D/Y) | `transfer_bakiyeDallari` | ✓ |
| `validateTransferParties` | kaynak ACTIVE değil | `transfer_kaynakDondurulmus_reddedilmeli` | ✓ |
| `freezeAccount` / `unfreezeAccount` / `closeAccount` | durum kontrolleri (D/Y) | `DurumGecisBlackBoxTest.*` | ✓ |
| `calculateInterest` | `PREMIUM ? 5 : 3` | `calculateInterest_standartHesap_dogruFaiz`, `calculateInterest_premiumHesap_dogruFaiz` | ✓ |
| `checkDailyWithdrawalLimit` | PREMIUM / STANDARD × aşıldı / aşılmadı (4 dal) | `withdraw_gunlukLimitKontrol_standart`, `withdraw_gunlukLimitKontrol_premium` | ✓ |
| `checkDepositLimit` | `PREMIUM ? 50.000 : 10.000`, `amount > limit` | `deposit_premiumLimitSinirlari`, `deposit_standartMaksimumuAsan_10000_01TL` | ✓ |
| `ensureSufficientBalance` | `amount >= balance` | `withdraw_bakiyedenFazla_reddedilmeli` | ✓ |
| `TransactionService.summarize` (TDD) | `status == SUCCESS && type == X` → `status != SUCCESS` dalı | — | ✗ |

**Kapsanamayan dal ve nedeni:** `TransactionService.summarize()` içindeki `t.getStatus() == SUCCESS` koşulunun
*yanlış* dalı. Uygulama hiçbir zaman `FAILED` kaydı oluşturmadığı için (**H-03**) bu dal mevcut kodla çalıştırılamaz.
Test verisi depoya doğrudan yazılarak kapsanabilirdi; ancak bu, uygulamanın üretemeyeceği bir durumu yapay olarak
kurmak olacağı için bilinçli olarak bırakıldı. H-03 düzeltildiğinde mevcut TDD testleriyle kendiliğinden kapsanır.

**Kod incelemesiyle bulunan ve beyaz kutu testiyle kanıtlanan hatalar:**

- **WB-07 (H-07)** `withdraw_oncekiGunCekimleri_limiteDahilEdilmemeli`: Testte bir gün beklenemeyeceği için dünkü
  4.000 TL'lik çekim `TransactionRepository` üzerinden `timestamp = now − 1 gün` ile yazıldı. Bugün 2.000 TL çekmek
  `LimitExceededException` ile reddedildi; çünkü `getDailyWithdrawalTotal()` tarih filtresi uygulamıyor.
- **WB-08 (H-13)** `createAccount_ayniNumaraUretilirse_benzersizlikKorunmali`: Servisin `Random` nesnesi
  `ReflectionTestUtils` ile, önce iki kez aynı değeri döndüren bir alt sınıfla değiştirildi. İki hesap da `1123456789`
  numarasını aldı; ne çakışma kontrolü ne de veritabanında `unique` kısıtı var.

---

## 4. TDD Uygulaması

- **Özellik:** `GET /api/accounts/{accountNumber}/summary` — toplam yatırılan (başarılı DEPOSIT), toplam çekilen
  (başarılı WITHDRAWAL) ve işlem sayısı. Transfer ve faiz toplamlara girmez, işlem sayısına girer; olmayan hesap → 404.
- **Testler:** `src/test/java/tr/edu/sakarya/bil002/tdd/HesapOzetiTddTest.java` (TDD-01 … TDD-04)
- **Kırmızı (Red):** Endpoint olmadığı için Spring 404 döndü; 4 testten 3'ü başarısız (404 beklenen testi zaten geçti):

  ```
  [ERROR] Tests run: 4, Failures: 3, Errors: 0, Skipped: 0
  [ERROR]   HesapOzetiTddTest.ozet_islemYok_sifirlar:53 Status expected:<200> but was:<404>
  [ERROR]   HesapOzetiTddTest.ozet_transferVeFaizToplamlaraGirmez:68 Status expected:<200> but was:<404>
  [ERROR]   HesapOzetiTddTest.ozet_yatirmaVeCekimToplamlari:40 Status expected:<200> but was:<404>
  ```
- **Yeşil (Green):** Testleri geçirecek en küçük değişiklik: `AccountController` içine, geçmiş listesi üzerinde iki
  `if` ile toplam alan ve `Map` döndüren bir metot eklendi. 4/4 yeşil.
- **Yeniden düzenleme (Refactor):** Hesaplama `TransactionService.summarize()` metoduna taşındı. Tekrarlayan `if`
  blokları `stream().filter().sum()` kullanan tek bir yardımcı metoda indirildi. `Map` yerine tipli `AccountSummary`
  record'u kullanıldı ve controller tek satıra indi. Davranış değişmedi, testler yeşil kaldı.
- **İlgili commit'ler:**

  | Adım | Commit | Mesaj |
  |---|---|---|
  | Red | `8dc3cea` | `test(red): hesap ozeti endpoint'i icin basarisiz testler` |
  | Green | `3b6c643` | `feat(green): hesap ozeti endpoint'i` |
  | Refactor | `6bd535a` | `refactor: ozet hesaplamasini TransactionService'e tasi` |

> `src/main/` altındaki tek değişiklik bu özelliktir (`AccountController`, `AccountService.getSummary`,
> `TransactionService.summarize`, `dto/AccountSummary`). Kasıtlı hatalara dokunulmadı.

---

## 5. BDD Senaryoları

Konum: `src/test/resources/features/` · Adımlar: `tr.edu.sakarya.bil002.bdd` paketinde
(`OrtakAdimlar`, `HesapAcmaAdimlari`, `ParaCekmeAdimlari`, `TransferAdimlari`, `HesapDurumuAdimlari`).
Adımlar arasındaki durum, senaryo kapsamlı (`@ScenarioScope`) `SenaryoBaglami` bean'i ile paylaşılır. Böylece aynı adım
cümlesi iki sınıfta tanımlanmaz. Hatayı yakalayan senaryolar ve `Examples` blokları `@hata` ile etiketlendi.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|---|---|---|---|
| `hesap_acma.feature` | 6 (2 senaryo + Outline 4 örnek) | R-1.x: geçerli açılış, null bakiye, geçersiz ad/tür, negatif bakiye | 5 ✓, 1 `@hata` ✗ (H-01) |
| `para_cekme.feature` | 9 (2 + Outline 5 örnek + 2) | R-3.x, günlük limit (Outline), tam bakiye, FROZEN hesap | 6 ✓, 3 `@hata` ✗ (H-04, H-05, H-06) |
| `transfer.feature` | 7 (Background + 2 + Outline 5) | R-4.x: başarılı, tam bakiye, kaynak FROZEN, yetersiz, 0 tutar, hedef FROZEN, aynı hesap | 5 ✓, 2 `@hata` ✗ (H-08, H-09) |
| `hesap_durumu.feature` | 11 (Outline 4 + Outline 4 + 3 `@hata`) | §4.2 geçerli ve geçersiz geçişler | 8 ✓, 3 `@hata` ✗ (H-10, H-11) |
| `faiz.feature` | 6 (Outline 2 + 3 `@hata` + 1) | R-8.x belge örnekleri, FROZEN hesap | 3 ✓, 3 `@hata` ✗ (H-12) |
| `islem_gecmisi.feature` | 3 (1 + Outline 2 `@hata`) | R-9.x sıralama, §6 FAILED kayıtları | 1 ✓, 2 `@hata` ✗ (H-03) |
| **Toplam** | **42** (+2 örnek senaryo) | | **28 ✓ + 14 `@hata` ✗** |

Örnek (`transfer.feature`):

```gherkin
  Scenario Outline: Kurala aykırı transfer reddedilir ve bakiyeler değişmez
    Given "<dondurulan>" hesabı dondurulmuş
    When "<gonderen>" hesabından "<alan>" hesabına <tutar> TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And "kaynak" hesabının bakiyesi 1000 TL olmalı
    And "hedef" hesabının bakiyesi 200 TL olmalı

    @hata
    Examples: Hedef durumu ve aynı hesap (R-4.3 H-08, R-4.4 H-09)
      | dondurulan | gonderen | alan   | tutar |
      | hedef      | kaynak   | hedef  | 100   |
      | hiçbiri    | kaynak   | kaynak | 100   |
```

---

## 6. Entegrasyon ve API Testleri

**MockMvc** (`src/test/java/tr/edu/sakarya/bil002/integration/`): `AccountControllerIntegrationTest` (17),
`TransactionControllerIntegrationTest` (5), `EszamanlilikTest` (2). Her endpoint için en az bir başarılı ve bir hatalı
istek; durum kodu, JSON gövdesi ve §7 hata formatı (`timestamp, status, error, message, path`) doğrulandı.

**Postman** (`docs/postman/bankaccount.postman_collection.json`): 35 istek, 4 klasör, 55 `pm.test` doğrulaması.
Hesap numarası `hesapNo/hesapNo2/hesapNo3` ortam değişkenleriyle taşınır. Yerel (`BIL002-Yerel`) ve canlı
(`BIL002-Canli`, `baseUrl = https://lab.mykucukkara.com/s/<TOKEN>`) ortam dosyaları ayrıdır. Yerel çalıştırma raporu:
`docs/postman/yerel-calistirma-raporu.html` → **55 doğrulamadan 46 geçti, 9 kırmızı (tamamı `[HATA]` istekleri)**.

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---|---|---|---|---|---|
| API-01 | POST | `/api/accounts` | 201 | 201 | ✓ |
| API-02 | POST | `/api/accounts` (boş ad) | 400 + §7 gövdesi | 400 | ✓ |
| API-03 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✓ |
| API-04 | POST | `/api/accounts` (initialBalance −1) | 400 | **201** | ✗ H-01 |
| API-05 | GET | `/api/accounts` | 200 | 200 | ✓ |
| API-06 | GET | `/api/accounts/{no}` | 200 | 200 | ✓ |
| API-07 | GET | `/api/accounts/1000000000` (yok) | 404 | **200 (boş gövde)** | ✗ H-14 |
| API-08 | POST | `/{no}/deposit` 500 | 200, bakiye 1500 | 200 | ✓ |
| API-09 | POST | `/{no}/deposit` eksik tutar / −5 / yok / 10.000,01 / FROZEN | 400 / 400 / 404 / 422 / 409 | aynı | ✓ |
| API-10 | POST | `/{no}/deposit` 0 | 400 | **200** | ✗ H-02 |
| API-11 | POST | `/{no}/withdraw` 200 / 9.000 / 4.800,01 / 0 / yok | 200 / 422 / 422 / 400 / 404 | aynı | ✓ |
| API-12 | POST | `/{no}/withdraw` (FROZEN) | 409 | **200** | ✗ H-04 |
| API-13 | POST | `/{no}/freeze`, `/unfreeze`, `/close` | 200 | 200 | ✓ |
| API-14 | POST | freeze/unfreeze/close geçersiz durum / yok | 409 / 404 | aynı | ✓ |
| API-15 | POST | `/{no}/close` (bakiye 250) | 409 | **200** | ✗ H-11 |
| API-16 | POST | `/{no}/interest` / FROZEN / yok | 200 / 409 / 404 | aynı | ✓ |
| API-17 | GET | `/{no}/transactions` / yok | 200 (en yeni ilk) / 404 | aynı | ✓ |
| API-18 | POST | `/api/transactions/transfer` | 200 + mesaj | 200 | ✓ |
| API-19 | POST | transfer eksik alan / 0 / yok / yetersiz / kaynak FROZEN | 400 / 400 / 404 / 422 / 409 | aynı | ✓ |
| API-20 | POST | transfer (hedef FROZEN) | 409 | **200** | ✗ H-08 |
| API-21 | POST | transfer (aynı hesap) | 400 | **200** | ✗ H-09 |
| API-22 | GET | `/api/transactions/{no}` / yok | 200 / 404 | aynı | ✓ |
| TDD-01..04 | GET | `/api/accounts/{no}/summary` | 200 / 404 | aynı | ✓ |

### 6.1 Canlı Servis Kabul ve Keşif Testi

Canlı servis: `https://lab.mykucukkara.com/s/<TOKEN>/` (token repoya yazılmadı).

**Postman kabul testi (canlı servis, `BIL002-Canli` ortamı, Collection Runner, 1 iterasyon):**

| Ölçüt | Yerel (localhost:8080) | Canlı (lab.mykucukkara.com) |
|---|---|---|
| İstek sayısı | 35 | 35 |
| Doğrulama (pm.test) | 55 | 55 |
| Geçen | 46 | 46 |
| Kırmızı | 9 | 9 |
| Hata (bağlantı/script) | 0 | 0 |
| Toplam süre | 0,71 sn | 14,44 sn |
| Ortalama yanıt süresi | 8 ms | 329 ms |

**Yorum:**

- Canlı servis yerel çalıştırmayla **birebir aynı davranışı** gösterdi: 9 kırmızı doğrulamanın tamamı `[HATA H-xx]`
  etiketli isteklere ait (H-01, H-02, H-04, H-08, H-09, H-10, H-11, H-12, H-14). Örneğin API-31'de bakiyeli hesap
  kapatma isteği `409` yerine `200` döndü (H-11). Hata etiketi taşımayan 26 isteğin tüm doğrulamaları geçti.
- Canlı ortamda yerelde görülmeyen yeni bir sapma (farklı durum kodu, farklı hata gövdesi, beklenmeyen 5xx) **bulunmadı**.
  Bu, raporlanan hataların yerel kurulumdan kaynaklanmadığını, uygulamanın kendisinde olduğunu doğrular.
- Ortalama yanıt süresi (329 ms) yerelden yüksek; fark ağ gecikmesi ve HTTPS/ters vekil katmanından geliyor.
  Tek kullanıcılı akışta zaman aşımı veya hata yok.
- Ekran görüntüsü repoya eklenmedi: istek adreslerinde kişisel token görünüyor.

---

## 7. Performans Testi Sonuçları

Plan: `performans/bankaccount-yuk-testi.jmx` (çalıştırma: `mvn -f performans/pom.xml verify`). Thread grupları sırayla
çalışır: hazırlık (3 hesap) → **50 kullanıcı × 60 sn aynı hesaba 10 TL yatırma + bakiye sorgulama** → **20 kullanıcı ×
30 sn B↔C ters yönlü 1 TL transfer** → tutarlılık kontrolü (JSR223 doğrulamaları). Kullanıcı başına 500 ms düşünme
süresi var. `User-Agent: Mozilla/5.0` başlığı eklendi.

**Yerel çalıştırma (localhost:8080)** — ham veri `performans/sonuclar/yerel/sonuclar.csv`, HTML rapor `performans/sonuclar/yerel/html-rapor/`

| Senaryo | Kullanıcı Sayısı | İstek | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---|---|---|---|---|---|---|
| POST deposit 10 TL (aynı hesap) | 50 | 2.870 | 1,50 | 2 | 48,2 | 0,00 |
| GET bakiye sorgula | 50 | 2.845 | 1,14 | 2 | 48,2 | 0,00 |
| POST transfer B → C 1 TL | 20 | 578 | 1,60 | 3 | 19,7 | **12,11** |
| POST transfer C → B 1 TL | 20 | 568 | 1,52 | 2 | 19,7 | **8,80** |
| **Toplam** | — | 6.868 | 1,37 | 2 | 75,8 | 1,78 |

![JMeter istatistikleri](img/jmeter-istatistik.png)

**Tutarlılık kontrolleri (`performans/sonuclar/yerel/tutarlilik.log`):**

```
TUTARLILIK A: Basarili DEPOSIT kaydi=2870, beklenen bakiye=28700.0, gercek bakiye=19280.0, fark=9420.0
TUTARLILIK BC: B=973.0, C=1018.0, toplam=1991.0 (beklenen 2000)
```

**Yorum:**

- **Darboğaz yok, ama tutarlılık yok.** Yanıt süreleri çok düşük (ort. ~1,4 ms, 90p 2–3 ms). Servis yükü rahat
  kaldırıyor. Asıl sorun hız değil, **doğruluk**.
- **Kayıp güncelleme (H-15):** 2.870 yatırma isteğinin tamamı `200 OK` döndü ve her biri için `DEPOSIT/SUCCESS`
  kaydı yazıldı. Buna rağmen bakiye 28.700 TL yerine 19.280 TL oldu: **9.420 TL kayboldu (%32,8)**. `deposit()`
  bakiyeyi okuyup üzerine yazıyor (*read-modify-write*). Ne `@Version` (iyimser kilit) ne de `SELECT … FOR UPDATE`
  (kötümser kilit) olduğu için eşzamanlı istekler birbirinin güncellemesini eziyor. Müşteriye "başarılı" denip parası
  hesaba geçmiyor.
- **Transferde para kaybı ve deadlock (H-16):** B + C toplamı 2.000 yerine 1.991 TL. Ters yönlü transferler iki
  hesabı ters sırada kilitlediği için H2 **deadlock** tespit edip işlemi geri alıyor ve istemci
  **500 Internal Server Error** alıyor (transferlerin %10,5'i). Kurallara uygun bir istek 500 ile düşmemeli. Başarılı
  transferlerde de kayıp güncelleme olduğu için toplam para korunmuyor (G-5 ihlali).
- Bu iki hata **tek istekle görünmez**; yalnızca eşzamanlılık altında ortaya çıkar. JUnit ile de tekrarlanabilir hale
  getirildi: `EszamanlilikTest` (16 iş parçacığı × 40 işlem). Ardışık 3 çalıştırmanın 3'ünde de kırmızı oldu.

**Canlı servis çalıştırması (lab.mykucukkara.com, 10.12.2026 16:06–16:08)** — komut:
`mvn -f performans/pom.xml verify -Dprotocol=https -Dhost=lab.mykucukkara.com -Dport=443 -DbasePath=/s/<TOKEN>`.
Aynı plan ve parametreler kullanıldı: 50 kullanıcı × 60 sn, 20 kullanıcı × 30 sn, 500 ms düşünme süresi.
Ham `.csv` sonuç dosyası repoya eklenmedi, çünkü her satırdaki URL kişisel token'ı içeriyor. Değerler JMeter HTML
raporunun *Statistics* tablosundan ve JMeter log dosyasından alındı.

| Senaryo | Kullanıcı Sayısı | İstek | Ort. Yanıt Süresi (ms) | 90p (ms) | Throughput (istek/sn) | Hata % |
|---|---|---|---|---|---|---|
| POST deposit 10 TL (aynı hesap) | 50 | 2.196 | 152,01 | 184,30 | ≈37 | 0,00 |
| GET bakiye sorgula | 50 | 2.167 | 145,99 | 175,00 | ≈37 | 0,00 |
| POST transfer B → C 1 TL | 20 | 447 | 150,33 | 172,40 | 15,07 | **0,89** |
| POST transfer C → B 1 TL | 20 | 436 | 141,43 | 158,00 | 15,13 | **0,92** |
| **Toplam** (hazırlık ve kontrol dahil) | — | 5.253 | 148,71 | 175,00 | 56,31 | 0,19 |

Bu toplamdaki 10 hatanın kaynağı şöyle: 8'i transferlerden gelen `500 Internal Server Error`, 2'si de aşağıdaki
tutarlılık kontrollerinden (KONTROL örnekleri).

```
TUTARLILIK A: Basarili DEPOSIT kaydi=2196, beklenen bakiye=21960.0, gercek bakiye=19850.0, fark=2110.0
TUTARLILIK BC: B=981.0, C=1015.0, toplam=1996.0 (beklenen 2000)
```

**Yerel ve canlı karşılaştırması:**

- **Hız:** Canlıda ortalama yanıt süresi ~1,4 ms'den ~149 ms'ye çıktı. Bu ağ ve HTTPS gecikmesinden geliyor.
  En uzun yanıt 2.306 ms oldu. 90p 175 ms'de kaldı, yani yük altında belirgin bir yavaşlama ya da darboğaz yok.
  Yanıtlar yavaşladığı için aynı sürede daha az istek gönderildi: 6.868 yerine 5.253.
- **H-15 canlıda da tekrarlandı:** 2.196 başarılı yatırma işlemine rağmen bakiye 21.960 yerine 19.850 TL.
  **2.110 TL (%9,6) kayıp** var. Oran yereldeki %32,8'den düşük, çünkü ağ gecikmesi istekleri zamana yayıyor ve
  çakışma ihtimali azalıyor. Ama hata ortamdan bağımsız: eşzamanlı istek olan her yerde para kaybediliyor.
- **H-16 canlıda da tekrarlandı:** Transferlerin %0,9'u `500` ile düştü (deadlock). B + C toplamı 2.000 yerine
  1.996 TL, yani 4 TL kayıp var.
- **Sonuç:** Servis performans hedefleri açısından yeterli, ama veri tutarlılığı açısından **üretime uygun değil**.
  Hesap bakiyesi güncellemelerine iyimser kilit (`@Version` + yeniden deneme) ya da kötümser kilit (`PESSIMISTIC_WRITE`)
  eklenmeli. Transferde de hesaplar sabit bir sırayla kilitlenmeli (ör. hesap numarasına göre).

---

## 8. CI/CD Pipeline

`.github/workflows/ci.yml` (değiştirilmedi): Checkstyle → derleme → **etiketsiz testler (zorunlu, yeşil)** →
`@hata` testleri (kırmızı beklenir, pipeline'ı bozmaz) → özet → JaCoCo raporu ve artifact'lar.

Yerelde CI adımlarının birebir tekrarı:

| Adım | Komut | Sonuç |
|---|---|---|
| Checkstyle | `mvn -B checkstyle:check` | ✓ 0 ihlal |
| Zorunlu testler | `mvn -B test -DexcludedGroups=hata` | ✓ **107 test, 0 hata** |
| Hata testleri | `mvn -B test -Dgroups=hata` | **43 test, 43 kırmızı** (beklenen) |

**GitHub Actions** — çalışma [#48529908045](https://github.com/Mecitt44/bil002-bankaccount-test-suite/actions/runs/48529908045)
(commit `8468456`): **success** ✓. Tüm adımlar yeşil.

| Adım | Sonuç |
|---|---|
| Checkstyle kontrolü | ✓ |
| Derleme | ✓ |
| Testleri çalıştır (`-DexcludedGroups=hata`) | ✓ `Tests run: 107, Failures: 0, Errors: 0` |
| Bulunan hata testlerini çalıştır (`@hata`) | kırmızı (beklenen, `continue-on-error`) `Tests run: 43, Failures: 40, Errors: 3` |
| Summary — `@hata` özeti | **Toplam: 43 · Hatayı yakalayan (kırmızı): 43 · Geçen: 0** |
| JaCoCo raporu + artifact'lar | ✓ |

![CI pipeline](img/ci-pipeline.png)
![CI @hata özeti](img/ci-hata-ozeti.png)

---

## 9. Bulunan Hatalar

| Hata No | Açıklama | Hangi Teknikle Bulundu | Etki Seviyesi |
|---|---|---|---|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | BVA, API, BDD, statik inceleme | Orta |
| H-02 | 0 TL para yatırma kabul ediliyor | EP, BVA, API, statik inceleme | Orta |
| H-03 | Reddedilen yatırma/çekim için FAILED işlem kaydı oluşturulmuyor | Kara kutu (§6), BDD | Düşük |
| H-04 | FROZEN hesaptan para çekilebiliyor; CLOSED hesapta yanlış hata kodu | EP, API, Postman, BDD | Yüksek |
| H-05 | Bakiyenin tamamı çekilemiyor | BVA, BDD | Orta |
| H-06 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | BVA, karar tablosu, BDD | Orta |
| H-07 | Önceki günlerin çekimleri günlük limite sayılıyor | Beyaz kutu (kod inceleme) | Yüksek |
| H-08 | Hedef hesap FROZEN/CLOSED iken transfer yapılabiliyor | Karar tablosu, API, Postman, BDD | Yüksek |
| H-09 | Bir hesaptan aynı hesaba transfer reddedilmiyor | Karar tablosu, API, Postman, BDD | Orta |
| H-10 | Zaten FROZEN olan hesap tekrar dondurulabiliyor | Durum geçişi, Postman, BDD | Orta |
| H-11 | Bakiyesi olan hesap kapatılabiliyor | Durum geçişi, API, Postman, BDD | Kritik |
| H-12 | Aylık faiz yanlış hesaplanıyor (kuruş atılıyor, tam sayı bölmesi) | Kara kutu (belge örnekleri), statik analiz (SpotBugs), BDD, Postman | Kritik |
| H-13 | Hesap numarası benzersizliği garanti edilmiyor | Beyaz kutu (kod inceleme) | Yüksek |
| H-14 | Olmayan hesap sorgusu 404 yerine 200 ve boş gövde döndürüyor | API, Postman | Orta |
| H-15 | Eşzamanlı yatırmalarda kayıp güncelleme, başarılı yatırmalar bakiyeye yansımıyor | Performans (JMeter), eşzamanlılık testi | Kritik |
| H-16 | Eşzamanlı ters yönlü transferlerde toplam para korunmuyor ve 500 deadlock hatası | Performans (JMeter), eşzamanlılık testi | Kritik |

> Her hata için: ilgili gereksinim kodu, hatayı yakalayan test metodu ve beklenen / gerçekleşen davranış aşağıdadır.

### H-01 — Negatif başlangıç bakiyesi kabul ediliyor
- **İhlal edilen gereksinim:** R-1.4 (`initialBalance` negatif ise reddedilir), §7 (400)
- **Yeniden üretme:** `POST /api/accounts` `{"ownerName":"Ali","accountType":"STANDARD","initialBalance":-1}`
- **Beklenen / Gerçekleşen:** 400 Bad Request / **201 Created**, bakiye −1,0 olan ACTIVE hesap
- **Yakalayan test:** `HesapAcmaBlackBoxTest.createAccount_negatifBakiye_reddedilmeli`, `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli`, `hesap_acma.feature` › Negatif başlangıç bakiyesi
- **Teknik:** BVA (0 − 1 kuruş), API · **Etki:** Orta

### H-02 — 0 TL yatırma kabul ediliyor
- **İhlal edilen gereksinim:** R-2.2 (`amount <= 0` reddedilir)
- **Yeniden üretme:** ACTIVE hesap (bakiye 1000) → `POST /{no}/deposit {"amount":0}`
- **Beklenen / Gerçekleşen:** 400, işlem kaydı FAILED / **200**, `DEPOSIT/SUCCESS` kaydı (tutar 0)
- **Yakalayan test:** `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli`, `deposit_sifirTL_sinirDegeri`, `AccountControllerIntegrationTest.deposit_sifirTutar_400Donmeli`
- **Teknik:** EP, BVA · **Etki:** Orta

### H-03 — Reddedilen işlemler için FAILED kaydı yok
- **İhlal edilen gereksinim:** R-2.7, R-3.8, §6 tablosu
- **Yeniden üretme:** STANDARD bakiye 100 → `deposit 20000` (limit, 422) veya `withdraw 500` (bakiye, 422) → `GET /{no}/transactions`
- **Beklenen / Gerçekleşen:** 1 kayıt: `DEPOSIT`/`WITHDRAWAL`, `FAILED`, `balanceAfter = 100` / **boş liste**
- **Yakalayan test:** `FaizVeIslemKaydiBlackBoxTest.islemKaydi_reddedilenYatirma_failedKaydiOlusmali`, `islemKaydi_reddedilenCekim_failedKaydiOlusmali`, `islem_gecmisi.feature`
- **Teknik:** Kara kutu (§6 kuralları), BDD · **Etki:** Düşük (kayıt/denetim eksikliği)

### H-04 — Dondurulmuş/kapalı hesaptan para çekme
- **İhlal edilen gereksinim:** R-3.3, §4.3, §7 (409)
- **Yeniden üretme:** STANDARD bakiye 1000 → `freeze` → `withdraw 100`
- **Beklenen / Gerçekleşen:** 409 Conflict, bakiye 1000 / **200 OK, bakiye 900**. CLOSED hesapta: 409 beklenirken **422 (yetersiz bakiye)**; durum kontrolü hiç yapılmıyor.
- **Yakalayan test:** `ParaCekmeBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli`, `withdraw_kapaliHesap_durumHatasiIleReddedilmeli`, `AccountControllerIntegrationTest.withdraw_dondurulmus_409Donmeli`, `para_cekme.feature` › Dondurulmuş hesaptan para çekilemez
- **Teknik:** EP (hesap durumu), API · **Etki:** Yüksek (dondurulmuş hesap koruması atlanıyor)

### H-05 — Bakiyenin tamamı çekilemiyor
- **İhlal edilen gereksinim:** R-3.4 (`amount <= bakiye`, çekim sonrası bakiye 0 olabilir)
- **Yeniden üretme:** STANDARD bakiye 300 → `withdraw 300`
- **Beklenen / Gerçekleşen:** 200, bakiye 0 / **422 "Yetersiz bakiye"**
- **Yakalayan test:** `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli`, `para_cekme.feature` › Bakiyenin tamamı çekilebilir
- **Teknik:** BVA · **Etki:** Orta (sınır değerde yanlış davranış)

### H-06 — PREMIUM günlük limit sınırı yanlış
- **İhlal edilen gereksinim:** §3 (limitler kapsayıcıdır: "PREMIUM hesaptan bir gün içinde toplam tam 20.000,00 TL çekilebilir")
- **Yeniden üretme:** PREMIUM bakiye 30.000 → `withdraw 20000`
- **Beklenen / Gerçekleşen:** 200, bakiye 10.000 / **422 "Günlük çekim limiti aşıldı"** (STANDARD'da 5.000 doğru çalışıyor)
- **Yakalayan test:** `ParaCekmeBlackBoxTest.withdraw_premiumGunlukLimitTam20000_kabulEdilmeli`, `para_cekme.feature` › PREMIUM tam limit
- **Teknik:** BVA, karar tablosu (tür × tutar) · **Etki:** Orta

### H-07 — Önceki günlerin çekimleri günlük limite dahil ediliyor
- **İhlal edilen gereksinim:** G-6, §3 ("yalnızca o gün yapılmış başarılı WITHDRAWAL işlemleri toplanır … her gün limit sıfırlanır")
- **Yeniden üretme:** STANDARD bakiye 9.000; dün 4.000 TL çekilmiş (kayıt `timestamp = dün`) → bugün `withdraw 2000`
- **Beklenen / Gerçekleşen:** 200 (bugünkü toplam 2.000 ≤ 5.000) / **422 "Günlük çekim limiti aşıldı"**. Müşteri bir kez 5.000 TL çektikten sonra **bir daha hiç** çekim yapamaz.
- **Yakalayan test:** `AccountServiceWhiteBoxTest.withdraw_oncekiGunCekimleri_limiteDahilEdilmemeli`
- **Teknik:** Beyaz kutu (kod incelemesi: `getDailyWithdrawalTotal` tarih filtresi yok; zaman test verisiyle kontrol edildi) · **Etki:** Yüksek

### H-08 — Hedef hesap durumu transferde kontrol edilmiyor
- **İhlal edilen gereksinim:** R-4.3 (her iki hesap da ACTIVE olmalı), §4.3 (FROZEN/CLOSED hesap transfer alamaz)
- **Yeniden üretme:** A (1000), B (200) → `freeze B` → `transfer A→B 100`
- **Beklenen / Gerçekleşen:** 409, bakiyeler 1000/200 / **200, bakiyeler 900/300**. CLOSED hedefe de para gönderilebiliyor; kapalı hesaba giden para erişilemez hale gelir.
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli`, `transfer_hedefKapali_reddedilmeli`, `TransactionControllerIntegrationTest.transfer_hedefDondurulmus_409`, `transfer.feature` (`@hata` Examples)
- **Teknik:** Karar tablosu (K3), API · **Etki:** Yüksek

### H-09 — Aynı hesaba transfer reddedilmiyor
- **İhlal edilen gereksinim:** R-4.4, §7 (400)
- **Yeniden üretme:** A (1000) → `transfer A→A 100`
- **Beklenen / Gerçekleşen:** 400 / **200 "Transfer başarılı"**. Bakiye değişmiyor ama hesaba iki adet `TRANSFER/SUCCESS` kaydı yazılıyor (yanıltıcı geçmiş).
- **Yakalayan test:** `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli`, `TransactionControllerIntegrationTest.transfer_ayniHesap_400`
- **Teknik:** Karar tablosu (K5) · **Etki:** Orta

### H-10 — FROZEN hesap tekrar dondurulabiliyor
- **İhlal edilen gereksinim:** R-5.1, §4.2 (FROZEN + freezeAccount → Reddedilir)
- **Yeniden üretme:** `freeze` → `freeze`
- **Beklenen / Gerçekleşen:** 409 / **200**
- **Yakalayan test:** `DurumGecisBlackBoxTest.donmus_freeze_reddedilir`, `hesap_durumu.feature`
- **Teknik:** Durum geçiş testi (ST-05) · **Etki:** Orta (yanlış hata kodu / geçersiz geçiş)

### H-11 — Bakiyesi olan hesap kapatılabiliyor
- **İhlal edilen gereksinim:** R-7.2 ("Bakiyesi olan hesap kapatılamaz, müşterinin parası kaybolmamalıdır"), §4.2
- **Yeniden üretme:** STANDARD bakiye 500 → `close` (ACTIVE veya FROZEN durumdan)
- **Beklenen / Gerçekleşen:** 409, durum değişmez / **200, CLOSED**. 500 TL kapalı bir hesapta kalır ve R-7.4 gereği hiçbir şekilde geri alınamaz.
- **Yakalayan test:** `DurumGecisBlackBoxTest.aktif_bakiyeliKapatma_reddedilir`, `donmus_bakiyeliKapatma_reddedilir`, `AccountControllerIntegrationTest.close_bakiyeliHesap_409Donmeli`
- **Teknik:** Durum geçiş testi (ST-04, ST-08) · **Etki:** Kritik (müşteri parası kaybı)

### H-12 — Aylık faiz yanlış
- **İhlal edilen gereksinim:** R-8.3 (`aylık_faiz = bakiye × oran / 12`, kuruşa yarım yukarı yuvarlanır) ve belgedeki örnek tablosu
- **Yeniden üretme:** STANDARD 1.000 → `interest`
- **Beklenen / Gerçekleşen:** 1.002,50 / **1.002,00**. PREMIUM 1.000 → 1.004,17 beklenir, **1.004,00** çıkar. PREMIUM 2.500,50 → 2.510,92 beklenir, **2.510,50** çıkar. Kod bakiyenin kuruşlarını atıyor (`longValue()`) ve tam sayı bölmesi yapıyor. Sonuç sistematik olarak müşteri aleyhine.
- **Yakalayan test:** `FaizVeIslemKaydiBlackBoxTest.faiz_belgedekiOrnekler_dogruHesaplanmali` (3 örnek), `faiz.feature`, Postman API-16; SpotBugs `ICAST_IDIV_CAST_TO_DOUBLE`
- **Teknik:** Kara kutu (belge örnekleri), statik analiz · **Etki:** Kritik (yanlış bakiye)

### H-13 — Hesap numarası benzersizliği garanti edilmiyor
- **İhlal edilen gereksinim:** R-1.5 ("Hiçbir koşulda … iki hesap aynı numarayı almamalıdır")
- **Yeniden üretme:** Rastgele üretici aynı değeri iki kez döndürdüğünde iki hesap aç (testte `Random` değiştirildi)
- **Beklenen / Gerçekleşen:** Farklı numaralar / **iki hesap da `1123456789`**. Sonrasında bu numarayla yapılan her istek `findByAccountNumber` birden fazla sonuç bulduğu için 500 hatası verir.
- **Yakalayan test:** `AccountServiceWhiteBoxTest.createAccount_ayniNumaraUretilirse_benzersizlikKorunmali`
- **Teknik:** Beyaz kutu (kod incelemesi: çakışma kontrolü ve `unique` kısıtı yok) · **Etki:** Yüksek (olasılığı düşük, sonucu ağır)

### H-14 — Olmayan hesap sorgusu 404 döndürmüyor
- **İhlal edilen gereksinim:** R-10.2 ("Hesap mevcut değilse 404 Not Found döner")
- **Yeniden üretme:** `GET /api/accounts/1000000000`
- **Beklenen / Gerçekleşen:** 404 + §7 hata gövdesi / **200 OK, boş gövde**
- **Yakalayan test:** `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli`, Postman API-08
- **Teknik:** API / entegrasyon · **Etki:** Orta (yanlış HTTP kodu)

### H-15 — Eşzamanlı yatırmalarda kayıp güncelleme
- **İhlal edilen gereksinim:** R-2.5 (`yeni bakiye = eski bakiye + amount`), R-2.6, G-4
- **Yeniden üretme:** Tek hesap (PREMIUM, 0 TL); 50 eşzamanlı kullanıcı 60 sn boyunca 10 TL yatırır → bakiye ile başarılı DEPOSIT sayısı karşılaştırılır
- **Beklenen / Gerçekleşen:** 2.870 × 10 = 28.700 TL / **19.280 TL (9.420 TL kayıp)**. JUnit'te 640 başarılı yatırma → ~1.150 TL.
- **Yakalayan test:** JMeter "3 - Tutarlılık kontrolü" › *Bakiye = başarılı DEPOSIT sayısı × 10*; `EszamanlilikTest.eszamanliYatirma_kayipGuncellemeOlmamali`
- **Teknik:** Performans / eşzamanlılık. **Yalnızca eşzamanlılık altında bulunabildi.** · **Etki:** Kritik (para kaybı)

### H-16 — Eşzamanlı transferlerde para kaybı ve 500 hatası
- **İhlal edilen gereksinim:** G-5 (atomiklik; toplam para korunmalı), R-4.6, §7 (beklenmeyen 500)
- **Yeniden üretme:** B (1000), C (1000); 20 kullanıcı 30 sn boyunca B→C ve C→B 1'er TL transfer
- **Beklenen / Gerçekleşen:** B + C = 2.000 ve geçerli transferler 200 / **B + C = 1.991**, isteklerin %10,5'i **500** (`Deadlock detected … "ACCOUNTS"`)
- **Yakalayan test:** JMeter *B + C toplamı 2000 olmalı*; `EszamanlilikTest.eszamanliTransfer_toplamKorunmali`
- **Teknik:** Performans / eşzamanlılık. **Yalnızca eşzamanlılık altında bulunabildi.** · **Etki:** Kritik

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**

| Teknik | Bulduğu hatalar | Gözlem |
|---|---|---|
| Statik analiz / kod inceleme | H-01…H-14 için şüphe; SpotBugs H-12 | En ucuz teknik. Neredeyse tüm mantık hatalarına işaret etti, ama her şüphenin bir testle kanıtlanması gerekti. |
| Denklik sınıfları | H-02, H-04 | Hesap **durumunu** ayrı bir girdi değişkeni gibi ele almak H-04'ü buldu. |
| Sınır değer analizi | H-01, H-02, H-05, H-06 | En verimli kara kutu tekniği oldu: `<` ↔ `<=` karışıklıkları yalnızca tam sınırda görünür. |
| Karar tablosu | H-06, H-08, H-09 | Koşul kombinasyonlarını sistematik sayınca "hedef durumu" ve "aynı hesap" sütunları atlanamadı. |
| Durum geçiş testi | H-10, H-11 | Tablonun **tüm** satırlarını test etmek, kolayca unutulan geçersiz geçişleri yakaladı. |
| Beyaz kutu | H-07, H-13 | **Yalnızca bu teknikle bulunabildi.** Kara kutu testiyle zaman (dün) ve rastgele sayı çakışması kontrol edilemez. |
| BDD | Mevcut hataları iş diliyle belgeledi | Yeni hata bulmadı, ama gereksinimleri yaşayan dokümantasyona çevirdi. |
| API / entegrasyon | H-14, HTTP kodu doğruluğu | Servis katmanı testleri controller'daki H-14'ü göremez. |
| Performans / eşzamanlılık | H-15, H-16 | **Yalnızca bu teknikle bulunabildi** ve en ağır hatalar bunlar. Tek istekte her şey doğru görünüyor. |

**Projeye yeniden başlasaydım:** Eşzamanlılık testine en sona bırakmadan, erkenden başlardım. En kritik iki hata
oradaydı ve tek istekle hiç görünmüyordu. Ayrıca zaman bağımlı kuralları (G-6) test etmek için uygulamanın bir
`Clock` bağımlılığı almasını önerirdim. Bu, beyaz kutu testinde veritabanına doğrudan kayıt yazma ihtiyacını ortadan
kaldırırdı.

---

## Yapay Zekâ Kullanımı Beyanı

Bu projenin test kodu, test senaryoları, Postman/JMeter dosyaları ve bu raporun taslağı **Claude (Anthropic) yapay zekâ
asistanı** desteğiyle hazırlanmıştır. İlgili commit'ler `Co-Authored-By: Claude` satırını içerir. Bulguların doğruluğu
testlerin çalıştırılmasıyla doğrulanmıştır.

---

# KISIM 2 — Selenium + Cucumber (Web Otomasyonu)

> Ayrıntılı gereksinimler: Kısım 2 — Selenium + Cucumber

Repo: https://github.com/Mecitt44/bil002-selenium-cucumber. Kullanılan araçlar: Java 17, Maven, Selenium 4.25,
Cucumber-JVM 7.18.1, JUnit 5 Platform Suite ve PicoContainer.

### K2.1 Seçilen Uygulama
- **Site / uygulama:** SauceDemo (Swag Labs), https://www.saucedemo.com
- **Neden seçildi:**
  - Proje dokümanında önerilen site bu.
  - Gerçek bir e-ticaret akışı var: giriş, ürün listesi, sepet ve ödeme.
  - Hazır test kullanıcıları var, örneğin `standard_user` ve `locked_out_user`.
  - Elemanlarda kararlı `data-test` öznitelikleri bulunuyor.
  - Kayıt gerektirmiyor ve veriler kalıcı değil, bu yüzden testler tekrarlanabilir.
- **Test edilen akışlar:**
  1. Giriş ve çıkış (geçerli ve geçersiz kimlik bilgileri)
  2. Ürün listesi, sıralama ve sepet yönetimi
  3. Ödeme ve sipariş tamamlama (form doğrulama ve tutar hesabı)

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|
| `giris.feature` | 3 (6 çalıştırma) | 2 pozitif, 1 negatif (4 örnek) | Evet (4 örnek) | Başarılı giriş. Boş kullanıcı adı, boş şifre, yanlış şifre ve kilitli kullanıcı için birebir hata mesajı. Menüden çıkış. |
| `urunler_ve_sepet.feature` | 4 (7 çalıştırma) | 4 pozitif | Evet (4 örnek) | Sepete 2 ürün ekleme (rozet ve sepet içeriği). Listeden ve sepet sayfasından ürün çıkarma. 4 sıralama seçeneğinde liste sırası ve ilk ürün. |
| `odeme.feature` | 2 (4 çalıştırma) | 1 pozitif, 1 negatif (3 örnek) | Evet (3 örnek) | Uçtan uca sipariş: ara toplam 39,98 ve toplam = ara toplam + vergi, ardından onay mesajı. Ad, soyad veya posta kodu eksikken hata mesajı. |
| **Toplam** | **9 senaryo / 17 çalıştırma** | | **3 Scenario Outline** | Her senaryoda en az bir JUnit 5 doğrulaması var. |

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|---|---|
| `BasePage` | Ortak taban sınıf. Tutar: `WebDriver`, 10 sn'lik `WebDriverWait`. Ortak metotlar: `gorunurBekle`, `tikla` (`elementToBeClickable`), `yaz`, `metin`, `urlIcerirBekle`. Ürün adından `data-test` kimliği üretir. |
| `LoginPage` | Giriş sayfası. Elemanlar: kullanıcı adı, şifre, giriş butonu, hata mesajı. |
| `InventoryPage` | Ürün listesi. İşlevler: başlık, ürün adları ve fiyatları, sepete ekleme ve çıkarma, sıralama (`Select`), sepet rozeti ve sepet linki. Yan menüden çıkış yapar. |
| `CartPage` | Sepet sayfası. İşlevler: ürün listesi, ürün çıkarma, ödemeye geçiş. |
| `CheckoutPage` | Ödeme akışının üç adımı. Bilgi formu: ad, soyad, posta kodu ve hata mesajı. Özet: ara toplam, vergi ve toplam. Onay: `complete-header`. |

Adım (step) sınıfları `GirisAdimlari`, `UrunVeSepetAdimlari` ve `OdemeAdimlari`'dır. Bu sınıflarda hiçbir `By` ya da
`findElement` çağrısı yok; yalnızca sayfa metotlarını kullanıyorlar. `WebDriver`, senaryo başına `TestBaglami` nesnesiyle
paylaşılıyor (PicoContainer). `Hooks` sınıfı senaryo sonunda tarayıcıyı kapatıyor ve başarısız senaryoya ekran
görüntüsü ekliyor.

### K2.4 Bekleme (Wait) Stratejisi

- Örtük bekleme bilerek kapatıldı (`implicitlyWait(Duration.ZERO)`), çünkü açık beklemeyle karışırsa bekleme
  süreleri öngörülemez hale geliyor.
- Tüm beklemeler `BasePage` içinde `WebDriverWait` + `ExpectedConditions` ile yapılıyor:
  - Elemanın görünmesini beklerken: `visibilityOfElementLocated`
  - Tıklamadan önce: `elementToBeClickable`
  - Sayfa geçişlerinde: `urlContains`, örneğin `/checkout-step-two.html`
  - Listelerde: `visibilityOfAllElementsLocatedBy`
- Sepete ekleme işleminden sonra butonun "Remove" haline gelmesi bekleniyor. Böylece rozet okunmadan önce React
  güncellemesi tamamlanmış oluyor. Sepetten çıkarmada da elemanın DOM'dan kalkması özel bir koşulla bekleniyor
  (`d -> d.findElements(...).isEmpty()`).
- Projede hiç `Thread.sleep` kullanılmadı.

### K2.5 Karşılaşılan Sorunlar ve Çözümler

| Sorun | Çözüm |
|---|---|
| Ortamdaki eski `chromedriver` (v147) PATH'te olduğu için Chrome 158 ile oturum açılamadı: `session not created`. | PATH'teki eski sürücü devreden çıkarıldı. Sürücü, Selenium Manager'ın tarayıcı sürümüne göre otomatik indirmesine bırakıldı. Gerekirse farklı bir Chrome/Chromium `-Dchrome.binary` ile seçilebiliyor. |
| (Önlem) Rozet, tıklamadan hemen sonra okunursa React güncellemesi bitmeden eski değer okunabilir. | Ekle/çıkar metotları, butonun durum değiştirmesini (Add ↔ Remove) bekledikten sonra dönüyor. |
| (Önlem) Sepet boşken rozet elemanı DOM'da hiç olmuyor; görünürlük beklemesi zaman aşımına düşerdi. | `sepetteKacUrunVar()` önce elemanın var olup olmadığına bakıyor (`findElements(...).isEmpty()`), yoksa 0 döndürüyor. |
| (Tasarım) Ürün butonlarının locator'ı her ürün için ayrı. | `data-test` kimliği ürün adından türetiliyor (`Sauce Labs Backpack` → `add-to-cart-sauce-labs-backpack`), böylece tek metot tüm ürünleri karşılıyor. |
| (Önlem) Senaryolar arasında sepet durumu taşınabilir. | Her senaryo yeni bir tarayıcı oturumunda çalışıyor (`TestBaglami` + `@After` ile `quit`). |

### K2.6 Çalıştırma Sonucu

Komut: `mvn test -Dheadless=true` (Chromium 158, headless).

```
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 25.54 s -- in tr.edu.sakarya.bil002.selenium.RunCucumberTest
[INFO] BUILD SUCCESS
```

- **9 senaryo, 17 çalıştırma: hepsi geçti.** HTML raporu `target/cucumber-rapor/index.html` dosyasında.
- **GitHub Actions'ta da yeşil:** [çalıştırma #48763114011](https://github.com/Mecitt44/bil002-selenium-cucumber/actions/runs/48763114011)
  aynı komutla headless Chrome üzerinde **17/17 geçti** (32 sn). Cucumber HTML raporu artifact olarak yükleniyor.
- **Doğrulamaların gerçekten çalıştığını kontrol ettim.** `odeme.feature` dosyasında beklenen ara toplamı kasıtlı
  olarak 39,99 yaptım. Senaryo `AssertionFailedError: expected: <39.99> but was: <39.98>` hatasıyla kırmızıya döndü.
  Sonra değeri geri aldım.

### K2.1 Seçilen Uygulama
- **Site / uygulama:**
- **Neden seçildi:**
- **Test edilen akışlar (en az 2):**

### K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama |
|---|---|---|---|---|

### K2.3 Page Object Model Yapısı

| Page Sınıfı | Sorumluluğu (hangi sayfa/eleman) |
|---|---|

### K2.4 Bekleme (Wait) Stratejisi

### K2.5 Karşılaşılan Sorunlar ve Çözümler

### K2.6 Çalıştırma Sonucu
