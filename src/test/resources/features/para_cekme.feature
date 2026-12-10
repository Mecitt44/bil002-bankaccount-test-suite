# Gereksinimler §3 ve §5.3 (R-3.x)
Feature: Para çekme
  Müşteri, hesabındaki parayı günlük limitler dahilinde çekmek istiyor

  Scenario: Bakiyeden düşük tutar çekilir
    Given "STANDARD" türünde 1000 TL bakiyeli aktif bir hesap var
    When hesaptan 400 TL çekilir
    Then hesap bakiyesi 600 TL olmalı
    And işlem geçmişinin en üstünde "WITHDRAWAL" kaydı olmalı

  Scenario: Bakiyeden fazla para çekilemez
    Given "STANDARD" türünde 1000 TL bakiyeli aktif bir hesap var
    When hesaptan 1000.01 TL çekilmeye çalışılır
    Then işlem "yetersiz bakiye veya limit" hatasıyla reddedilmeli
    And hesap bakiyesi 1000 TL olmalı

  Scenario Outline: Günlük çekim limiti hesap türüne göre uygulanır
    Given "<tur>" türünde 30000 TL bakiyeli aktif bir hesap var
    When hesaptan <tutar> TL çekilmeye çalışılır
    Then çekimin sonucu "<sonuc>" olmalı

    Examples: Limit içinde ve dışında
      | tur      | tutar    | sonuc    |
      | STANDARD | 5000     | başarılı |
      | STANDARD | 5000.01  | reddedil |
      | PREMIUM  | 19999.99 | başarılı |
      | PREMIUM  | 20000.01 | reddedil |

    @hata
    Examples: PREMIUM tam limit (§3, H-06)
      | tur     | tutar | sonuc    |
      | PREMIUM | 20000 | başarılı |

  @hata
  Scenario: Bakiyenin tamamı çekilebilir (R-3.4, H-05)
    Given "STANDARD" türünde 300 TL bakiyeli aktif bir hesap var
    When hesaptan 300 TL çekilir
    Then hesap bakiyesi 0 TL olmalı

  @hata
  Scenario: Dondurulmuş hesaptan para çekilemez (R-3.3, H-04)
    Given "STANDARD" türünde 1000 TL bakiyeli aktif bir hesap var
    And hesap dondurulur
    When hesaptan 100 TL çekilmeye çalışılır
    Then işlem "hesap durumu" hatasıyla reddedilmeli
    And hesap bakiyesi 1000 TL olmalı
