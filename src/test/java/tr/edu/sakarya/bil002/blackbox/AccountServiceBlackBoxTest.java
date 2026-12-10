package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmalıdır.
 * Kaynak kodu okumadan, girdi/çıktı davranışını test edin.
 *
 * <p>Her test yeni bir hesap açar (testler aynı bellek içi veritabanını paylaşır).
 * Kasıtlı bir hatayı yakalayan testler {@code @Tag("hata")} ile işaretlenmiştir.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    private Account yeniHesap(String tur, double bakiye) {
        return accountService.createAccount("Kara Kutu", tur, bakiye);
    }

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    private AccountStatus durum(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getStatus();
    }

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================

    @Test
    @DisplayName("EP-01 | R-2.5: geçerli sınıf (0 < tutar <= limit) yatırma başarılı")
    void deposit_gecerliMiktar_basarili() {
        Account hesap = yeniHesap("STANDARD", 1000.0);

        Account sonuc = accountService.deposit(hesap.getAccountNumber(), 500.0);

        assertEquals(1500.0, sonuc.getBalance(), DELTA);
        assertEquals(1500.0, bakiye(hesap), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-02 | R-2.2: tutar = 0 geçersiz sınıf, reddedilmeli (Rapor: H-02)")
    void deposit_sifirMiktar_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 1000.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("EP-03 | R-2.2: negatif tutar geçersiz sınıf, reddedilmeli")
    void deposit_negatifMiktar_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 1000.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), -100.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("EP-04 | R-2.3: FROZEN hesaba yatırma reddedilmeli, bakiye değişmemeli")
    void deposit_dondurulmusHesap_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("EP-05 | R-2.3: CLOSED hesaba yatırma reddedilmeli")
    void deposit_kapaliHesap_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 100.0));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Test
    @Tag("hata")
    @DisplayName("BVA-01 | R-2.2: alt sınır 0,00 TL reddedilmeli (Rapor: H-02)")
    void deposit_sifirTL_sinirDegeri() {
        Account hesap = yeniHesap("PREMIUM", 0.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 0.0));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("BVA-02 | R-2.2/G-1: alt sınırın hemen üstü 0,01 TL kabul edilmeli")
    void deposit_birKurus_minimumGecerli() {
        Account hesap = yeniHesap("STANDARD", 0.0);

        accountService.deposit(hesap.getAccountNumber(), 0.01);

        assertEquals(0.01, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("BVA-03 | R-2.4: STANDARD üst sınır tam 10.000,00 TL kabul edilmeli")
    void deposit_standartMaksimum_10000TL() {
        Account hesap = yeniHesap("STANDARD", 0.0);

        accountService.deposit(hesap.getAccountNumber(), 10_000.0);

        assertEquals(10_000.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("BVA-04 | R-2.4: STANDARD üst sınırın hemen üstü 10.000,01 TL reddedilmeli")
    void deposit_standartMaksimumuAsan_10000_01TL() {
        Account hesap = yeniHesap("STANDARD", 0.0);

        assertThrows(LimitExceededException.class,
                () -> accountService.deposit(hesap.getAccountNumber(), 10_000.01));
        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("BVA-05 | R-3.4: bakiyenin tamamı çekilebilmeli, bakiye 0 olmalı (Rapor: H-05)")
    void withdraw_tamBakiye_cekilebilmeli() {
        Account hesap = yeniHesap("STANDARD", 300.0);

        accountService.withdraw(hesap.getAccountNumber(), 300.0);

        assertEquals(0.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("BVA-06 | R-3.4: bakiye + 0,01 TL çekim reddedilmeli")
    void withdraw_bakiyedenFazla_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 300.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.withdraw(hesap.getAccountNumber(), 300.01));
        assertEquals(300.0, bakiye(hesap), DELTA);
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    @DisplayName("ST-01 | §4.2: ACTIVE --freeze--> FROZEN, bakiye korunur (R-5.2)")
    void hesap_aktiftenDonduruldu() {
        Account hesap = yeniHesap("STANDARD", 750.0);

        accountService.freezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.FROZEN, durum(hesap));
        assertEquals(750.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("ST-06 | §4.2: FROZEN --unfreeze--> ACTIVE, bakiye korunur (R-6.2)")
    void hesap_donduruldutanAktife() {
        Account hesap = yeniHesap("STANDARD", 750.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        accountService.unfreezeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.ACTIVE, durum(hesap));
        assertEquals(750.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("ST-03 | §4.2: ACTIVE --close [bakiye=0]--> CLOSED")
    void hesap_aktiftenKapali() {
        Account hesap = yeniHesap("STANDARD", 0.0);

        accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("ST-10 | §4.2/R-7.4: CLOSED --unfreeze--> reddedilir, hesap tekrar açılamaz")
    void hesap_kapaliHesapYenidenAcilamaz() {
        Account hesap = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.unfreezeAccount(hesap.getAccountNumber()));
        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    @Test
    @DisplayName("ST-07 | §4.2: FROZEN --close [bakiye=0]--> CLOSED")
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        Account hesap = yeniHesap("STANDARD", 0.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        accountService.closeAccount(hesap.getAccountNumber());

        assertEquals(AccountStatus.CLOSED, durum(hesap));
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    @DisplayName("DT-K1 | R-4.6: iki hesap ACTIVE, farklı, bakiye yeterli -> transfer başarılı")
    void transfer_ikisiDeAktif_basarili() {
        Account kaynak = yeniHesap("STANDARD", 1000.0);
        Account hedef = yeniHesap("STANDARD", 200.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 250.0);

        assertEquals(750.0, bakiye(kaynak), DELTA);
        assertEquals(450.0, bakiye(hedef), DELTA);
    }

    @Test
    @DisplayName("DT-K2 | R-4.3: kaynak FROZEN -> transfer reddedilmeli, bakiyeler değişmemeli")
    void transfer_kaynakDondurulmus_reddedilmeli() {
        Account kaynak = yeniHesap("STANDARD", 1000.0);
        Account hedef = yeniHesap("STANDARD", 200.0);
        accountService.freezeAccount(kaynak.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(200.0, bakiye(hedef), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-K3 | R-4.3: hedef FROZEN -> transfer reddedilmeli (Rapor: H-08)")
    void transfer_hedefDondurulmus_reddedilmeli() {
        Account kaynak = yeniHesap("STANDARD", 1000.0);
        Account hedef = yeniHesap("STANDARD", 200.0);
        accountService.freezeAccount(hedef.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(200.0, bakiye(hedef), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-K4 | R-4.3: hedef CLOSED -> transfer reddedilmeli (Rapor: H-08)")
    void transfer_hedefKapali_reddedilmeli() {
        Account kaynak = yeniHesap("STANDARD", 1000.0);
        Account hedef = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(hedef.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(kaynak), DELTA);
        assertEquals(0.0, bakiye(hedef), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("DT-K5 | R-4.4: aynı hesaba transfer reddedilmeli (Rapor: H-09)")
    void transfer_ayniHesap_reddedilmeli() {
        Account hesap = yeniHesap("STANDARD", 1000.0);

        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(hesap.getAccountNumber(), hesap.getAccountNumber(), 100.0));
        assertEquals(1000.0, bakiye(hesap), DELTA);
    }
}
