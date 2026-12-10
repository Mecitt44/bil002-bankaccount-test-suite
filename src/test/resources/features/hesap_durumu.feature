# Gereksinimler §4 — durum geçişleri
Feature: Hesap durumu yönetimi
  Banka, hesapları dondurabilmeli, çözebilmeli ve kapatabilmeli

  Scenario Outline: Geçerli durum geçişleri
    Given "STANDARD" türünde <bakiye> TL bakiyeli aktif bir hesap var
    And hesap "<baslangic>" durumuna getirilmiş
    When hesap için "<olay>" işlemi yapılır
    Then hesap "<yeni>" durumda olmalı
    And hesap bakiyesi <bakiye> TL olmalı

    Examples:
      | bakiye | baslangic | olay     | yeni   |
      | 500    | ACTIVE    | dondur   | FROZEN |
      | 500    | FROZEN    | çöz      | ACTIVE |
      | 0      | ACTIVE    | kapat    | CLOSED |
      | 0      | FROZEN    | kapat    | CLOSED |

  Scenario Outline: Geçersiz durum geçişleri reddedilir
    Given "STANDARD" türünde <bakiye> TL bakiyeli aktif bir hesap var
    And hesap "<baslangic>" durumuna getirilmiş
    When hesap için "<olay>" işlemi yapılmaya çalışılır
    Then işlem "hesap durumu" hatasıyla reddedilmeli
    And hesap "<baslangic>" durumda olmalı

    Examples:
      | bakiye | baslangic | olay   |
      | 500    | ACTIVE    | çöz    |
      | 0      | CLOSED    | dondur |
      | 0      | CLOSED    | çöz    |
      | 0      | CLOSED    | kapat  |

    @hata
    Examples: Hatalı uygulanan geçişler (§4.2, R-7.2 — H-10, H-11)
      | bakiye | baslangic | olay   |
      | 500    | FROZEN    | dondur |
      | 500    | ACTIVE    | kapat  |
      | 500    | FROZEN    | kapat  |
