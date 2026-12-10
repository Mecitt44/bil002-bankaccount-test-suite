package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu — Hesap açma (GEREKSINIMLER §5.1, R-1.x). EP + BVA.
 */
@SpringBootTest
class HesapAcmaBlackBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("EP-06 | R-1.5/R-1.6: geçerli girdi -> ACTIVE hesap, 10 haneli numara")
    void createAccount_gecerliGirdi_aktifHesapOlusur() {
        Account hesap = accountService.createAccount("Ayşe Yılmaz", "STANDARD", 1000.0);

        assertEquals(AccountStatus.ACTIVE, hesap.getStatus());
        assertEquals(1000.0, hesap.getBalance(), DELTA);
        assertTrue(hesap.getAccountNumber().matches("[1-9][0-9]{9}"),
                "Hesap numarası 10 haneli ve 0 ile başlamayan olmalı: " + hesap.getAccountNumber());
    }

    @ParameterizedTest(name = "EP-07 | R-1.1: ownerName=''{0}'' reddedilmeli")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void createAccount_gecersizAd_reddedilmeli(String ad) {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount(ad, "STANDARD", 100.0));
    }

    @ParameterizedTest(name = "EP-08 | R-1.2: accountType=''{0}'' reddedilmeli")
    @NullAndEmptySource
    @ValueSource(strings = {"standard", "Premium", "GOLD", " STANDARD"})
    void createAccount_gecersizTur_reddedilmeli(String tur) {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali Veli", tur, 100.0));
    }

    @Test
    @DisplayName("EP-09 | R-1.3: initialBalance null -> bakiye 0.0")
    void createAccount_nullBakiye_sifirKabulEdilir() {
        Account hesap = accountService.createAccount("Ali Veli", "PREMIUM", null);

        assertEquals(0.0, hesap.getBalance(), DELTA);
    }

    @Test
    @DisplayName("BVA-07 | R-1.4: initialBalance = 0 sınırı kabul edilmeli")
    void createAccount_sifirBakiye_kabulEdilir() {
        Account hesap = accountService.createAccount("Ali Veli", "STANDARD", 0.0);

        assertEquals(0.0, hesap.getBalance(), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-08 | R-1.4: initialBalance = -0,01 reddedilmeli (Rapor: H-01)")
    void createAccount_negatifBakiye_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ali Veli", "STANDARD", -0.01));
    }

    @Test
    @DisplayName("EP-10 | R-1.7: hesap açılışında işlem kaydı oluşmaz")
    void createAccount_islemKaydiOlusmaz() {
        Account hesap = accountService.createAccount("Ali Veli", "STANDARD", 500.0);

        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty());
    }
}
