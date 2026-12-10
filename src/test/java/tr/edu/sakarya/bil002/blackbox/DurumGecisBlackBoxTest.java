package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu — Durum geçiş tablosu (GEREKSINIMLER §4.2) geçersiz geçişleri.
 * Geçerli geçişler (ST-01, ST-03, ST-06, ST-07) ve ST-10 AccountServiceBlackBoxTest içindedir.
 */
@SpringBootTest
class DurumGecisBlackBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    private Account hesap(double bakiye) {
        return accountService.createAccount("Durum", "STANDARD", bakiye);
    }

    private Account guncel(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber());
    }

    @Test
    @DisplayName("ST-02 | ACTIVE --unfreeze--> reddedilir, ACTIVE kalır")
    void aktif_unfreeze_reddedilir() {
        Account h = hesap(100.0);

        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, guncel(h).getStatus());
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-04 | R-7.2: ACTIVE --close [bakiye!=0]--> reddedilir (Rapor: H-11)")
    void aktif_bakiyeliKapatma_reddedilir() {
        Account h = hesap(500.0);

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.ACTIVE, guncel(h).getStatus());
        assertEquals(500.0, guncel(h).getBalance(), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-05 | R-5.1: FROZEN --freeze--> reddedilir, zaten dondurulmuş (Rapor: H-10)")
    void donmus_freeze_reddedilir() {
        Account h = hesap(100.0);
        accountService.freezeAccount(h.getAccountNumber());

        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, guncel(h).getStatus());
    }

    @Test
    @Tag("hata")
    @DisplayName("ST-08 | R-7.2: FROZEN --close [bakiye!=0]--> reddedilir (Rapor: H-11)")
    void donmus_bakiyeliKapatma_reddedilir() {
        Account h = hesap(500.0);
        accountService.freezeAccount(h.getAccountNumber());

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.FROZEN, guncel(h).getStatus());
    }

    @Test
    @DisplayName("ST-09 | CLOSED --freeze--> reddedilir")
    void kapali_freeze_reddedilir() {
        Account h = hesap(0.0);
        accountService.closeAccount(h.getAccountNumber());

        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, guncel(h).getStatus());
    }

    @Test
    @DisplayName("ST-11 | CLOSED --close--> reddedilir, zaten kapalı")
    void kapali_close_reddedilir() {
        Account h = hesap(0.0);
        accountService.closeAccount(h.getAccountNumber());

        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(h.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, guncel(h).getStatus());
    }
}
