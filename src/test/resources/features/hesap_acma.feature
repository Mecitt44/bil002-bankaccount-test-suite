# Gereksinimler §5.1 (R-1.x)
Feature: Hesap açma
  Müşteri, adını ve hesap türünü vererek yeni bir banka hesabı açmak istiyor

  Scenario: Geçerli bilgilerle STANDARD hesap açılır
    When "Ayşe Yılmaz" adına "STANDARD" türünde 1000 TL ile hesap açılır
    Then hesap "ACTIVE" durumda olmalı
    And hesap bakiyesi 1000 TL olmalı
    And hesap numarası 10 haneli olmalı
    And hesabın işlem geçmişi boş olmalı

  Scenario: Başlangıç bakiyesi verilmezse bakiye sıfırdır
    When "Ali Veli" adına "PREMIUM" türünde başlangıç bakiyesi vermeden hesap açılır
    Then hesap bakiyesi 0 TL olmalı

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz
    When "<ad>" adına "<tur>" türünde <bakiye> TL ile hesap açılmaya çalışılır
    Then işlem "geçersiz girdi" hatasıyla reddedilmeli

    Examples: Geçersiz ad veya tür
      | ad       | tur      | bakiye |
      |          | STANDARD | 100    |
      | Ali Veli | GOLD     | 100    |
      | Ali Veli | standard | 100    |

    @hata
    Examples: Negatif başlangıç bakiyesi (R-1.4, H-01)
      | ad       | tur      | bakiye |
      | Ali Veli | STANDARD | -50    |
