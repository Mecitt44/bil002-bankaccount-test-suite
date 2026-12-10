package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu — Para çekme ve limitler (GEREKSINIMLER §3, §5.2, §5.3).
 * Limit karar tablosu: hesap türü x (bugünkü çekimler + yeni tutar).
 */
@SpringBootTest
class ParaCekmeBlackBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    @Test
    @DisplayName("EP-11 | R-3.6: geçerli çekim -> yeni bakiye = eski - tutar")
    void withdraw_gecerliMiktar_basarili() {
        Account hesap = accountService.createAccount("Çekim", "STANDARD", 1000.0);

        accountService.withdraw(hesap.getAccountNumber(), 400.0);

        assertEquals(600.0, bakiye(hesap), DELTA);
    }

    @ParameterizedTest(name = "EP-12 | R-3.2: tutar={0} reddedilmeli")
    @CsvSource({"0.0", "-50.0"})
    void withdraw_sifirVeNegatif_reddedilmeli(double tutar) {
        Account hesap = accountService.createAccount("Çekim", "STANDARD", 1000.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), tutar));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-13 | R-3.3: FROZEN hesaptan çekim reddedilmeli (Rapor: H-04)")
    void withdraw_dondurulmusHesap_reddedilmeli() {
        Account hesap = accountService.createAccount("Çekim", "STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-14 | R-3.3/§7: CLOSED hesaptan çekim 409 (durum hatası) ile reddedilmeli (Rapor: H-04)")
    void withdraw_kapaliHesap_durumHatasiIleReddedilmeli() {
        Account hesap = accountService.createAccount("Çekim", "STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 10.0));
    }

    @Test
    @DisplayName("EP-15 | R-3.1: olmayan hesaptan çekim -> hesap bulunamadı")
    void withdraw_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class,
                () -> accountService.withdraw("9999999999", 10.0));
    }

    // ---- Günlük limit: karar tablosu / BVA (hesap türü x toplam) ----

    @ParameterizedTest(name = "DT-L | {0}: önceki={1} + yeni={2} -> izin={3}")
    @CsvSource({
        "STANDARD, 0,        5000.00,  true",
        "STANDARD, 0,        5000.01,  false",
        "STANDARD, 3000,     2000.00,  true",
        "STANDARD, 3000,     2000.01,  false",
        "PREMIUM,  0,        19999.99, true",
        "PREMIUM,  0,        20000.01, false",
        "PREMIUM,  15000,    5000.01,  false"
    })
    void withdraw_gunlukLimit_kararTablosu(String tur, double onceki, double yeni, boolean izin) {
        Account hesap = accountService.createAccount("Limit", tur, 0.0);
        accountService.deposit(hesap.getAccountNumber(), 10_000.0);
        accountService.deposit(hesap.getAccountNumber(), 10_000.0);
        accountService.deposit(hesap.getAccountNumber(), 10_000.0);
        if (onceki > 0) {
            accountService.withdraw(hesap.getAccountNumber(), onceki);
        }
        double oncekiBakiye = bakiye(hesap);

        if (izin) {
            assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), yeni));
            assertEquals(oncekiBakiye - yeni, bakiye(hesap), DELTA);
        } else {
            assertThrows(LimitExceededException.class,
                    () -> accountService.withdraw(hesap.getAccountNumber(), yeni));
            assertEquals(oncekiBakiye, bakiye(hesap), DELTA);
        }
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-09 | §3: PREMIUM günlük toplam tam 20.000,00 TL kabul edilmeli (Rapor: H-06)")
    void withdraw_premiumGunlukLimitTam20000_kabulEdilmeli() {
        Account hesap = accountService.createAccount("Limit", "PREMIUM", 0.0);
        accountService.deposit(hesap.getAccountNumber(), 30_000.0);

        accountService.withdraw(hesap.getAccountNumber(), 20_000.0);

        assertEquals(10_000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("BVA-10 | §3: PREMIUM tek seferlik yatırma tam 50.000 kabul, 50.000,01 red")
    void deposit_premiumLimitSinirlari() {
        Account hesap = accountService.createAccount("Limit", "PREMIUM", 0.0);

        accountService.deposit(hesap.getAccountNumber(), 50_000.0);
        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 50_000.01));
        assertEquals(50_000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("DT-L8 | R-4.8: transferler günlük çekim limitine dahil edilmez")
    void withdraw_transferLimiteDahilEdilmez() {
        Account kaynak = accountService.createAccount("Limit", "STANDARD", 0.0);
        Account hedef = accountService.createAccount("Hedef", "STANDARD", 0.0);
        accountService.deposit(kaynak.getAccountNumber(), 10_000.0);
        accountService.deposit(kaynak.getAccountNumber(), 10_000.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 8_000.0);

        assertDoesNotThrow(() -> accountService.withdraw(kaynak.getAccountNumber(), 5_000.0));
        assertEquals(7_000.0, bakiye(kaynak), DELTA);
    }

    @Test
    @DisplayName("DT-L9 | §3: başarısız çekim denemeleri limite dahil edilmez")
    void withdraw_basarisizDenemeLimiteDahilEdilmez() {
        Account hesap = accountService.createAccount("Limit", "STANDARD", 3000.0);
        assertThrows(RuntimeException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 4000.0));
        accountService.deposit(hesap.getAccountNumber(), 3000.0);

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 5000.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }
}
