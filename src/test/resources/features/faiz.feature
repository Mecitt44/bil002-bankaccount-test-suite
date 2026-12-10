# Gereksinimler §5.8 (R-8.x)
Feature: Aylık faiz
  Banka, aktif hesaplara hesap türüne göre aylık faiz uygular

  Scenario Outline: Aylık faiz belgedeki formüle göre hesaplanır
    Given "<tur>" türünde <bakiye> TL bakiyeli aktif bir hesap var
    When hesaba aylık faiz uygulanır
    Then hesap bakiyesi <yeni> TL olmalı
    And işlem geçmişinin en üstünde "INTEREST" kaydı olmalı

    Examples: Sonucu tam sayı olan örnekler
      | tur      | bakiye | yeni  |
      | STANDARD | 12000  | 12030 |
      | PREMIUM  | 2400   | 2410  |

    @hata
    Examples: Kuruşlu sonuçlar (R-8.3, H-12)
      | tur      | bakiye  | yeni    |
      | STANDARD | 1000    | 1002.50 |
      | PREMIUM  | 1000    | 1004.17 |
      | PREMIUM  | 2500.50 | 2510.92 |

  Scenario: Dondurulmuş hesaba faiz uygulanmaz
    Given "PREMIUM" türünde 1000 TL bakiyeli aktif bir hesap var
    And hesap dondurulur
    When hesaba aylık faiz uygulanmaya çalışılır
    Then işlem "hesap durumu" hatasıyla reddedilmeli
    And hesap bakiyesi 1000 TL olmalı
