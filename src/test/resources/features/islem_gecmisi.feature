# Gereksinimler §5.9 ve §6
Feature: İşlem geçmişi
  Müşteri, hesabındaki tüm işlemleri en yeniden eskiye görmek istiyor

  Scenario: Başarılı işlemler en yeniden eskiye listelenir
    Given "STANDARD" türünde 1000 TL bakiyeli aktif bir hesap var
    When hesaba 500 TL yatırılıp ardından 200 TL çekilir
    Then işlem geçmişinde 2 kayıt olmalı
    And işlem geçmişinin en üstünde "WITHDRAWAL" kaydı olmalı
    And en üstteki kaydın işlem sonrası bakiyesi 1300 TL olmalı

  @hata
  Scenario Outline: Reddedilen yatırma/çekim denemesi FAILED olarak kaydedilir (R-2.7, R-3.8, H-03)
    Given "STANDARD" türünde 100 TL bakiyeli aktif bir hesap var
    When hesaba "<islem>" işlemi <tutar> TL ile denenir
    Then işlem geçmişinin en üstünde "<tip>" tipinde "FAILED" kaydı olmalı
    And hesap bakiyesi 100 TL olmalı

    Examples:
      | islem   | tutar | tip        |
      | yatırma | 20000 | DEPOSIT    |
      | çekme   | 500   | WITHDRAWAL |
