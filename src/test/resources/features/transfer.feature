# Gereksinimler §5.4 (R-4.x)
Feature: Hesaplar arası transfer
  Müşteri, bir hesabından başka bir hesaba para göndermek istiyor

  Background:
    Given "STANDARD" türünde 1000 TL bakiyeli "kaynak" hesabı var
    And "STANDARD" türünde 200 TL bakiyeli "hedef" hesabı var

  Scenario: İki aktif hesap arasında transfer yapılır
    When "kaynak" hesabından "hedef" hesabına 250 TL transfer edilir
    Then "kaynak" hesabının bakiyesi 750 TL olmalı
    And "hedef" hesabının bakiyesi 450 TL olmalı
    And iki hesabın da geçmişinde "TRANSFER" kaydı olmalı

  Scenario: Bakiyenin tamamı transfer edilebilir
    When "kaynak" hesabından "hedef" hesabına 1000 TL transfer edilir
    Then "kaynak" hesabının bakiyesi 0 TL olmalı

  Scenario Outline: Kurala aykırı transfer reddedilir ve bakiyeler değişmez
    Given "<dondurulan>" hesabı dondurulmuş
    When "<gonderen>" hesabından "<alan>" hesabına <tutar> TL transfer edilmeye çalışılır
    Then transfer reddedilmeli
    And "kaynak" hesabının bakiyesi 1000 TL olmalı
    And "hedef" hesabının bakiyesi 200 TL olmalı

    Examples: Kaynak kuralları
      | dondurulan | gonderen | alan  | tutar   |
      | kaynak     | kaynak   | hedef | 100     |
      | hiçbiri    | kaynak   | hedef | 1000.01 |
      | hiçbiri    | kaynak   | hedef | 0       |

    @hata
    Examples: Hedef durumu ve aynı hesap (R-4.3 H-08, R-4.4 H-09)
      | dondurulan | gonderen | alan   | tutar |
      | hedef      | kaynak   | hedef  | 100   |
      | hiçbiri    | kaynak   | kaynak | 100   |
