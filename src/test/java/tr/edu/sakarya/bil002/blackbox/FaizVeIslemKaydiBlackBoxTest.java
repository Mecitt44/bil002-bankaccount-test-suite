package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Kara kutu — Faiz (GEREKSINIMLER §5.8) ve işlem kayıtları (§5.9, §6).
 */
@SpringBootTest
class FaizVeIslemKaydiBlackBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @ParameterizedTest(name = "FZ | {0} bakiye={1} -> yeni bakiye={2}")
    @CsvSource({
        "STANDARD, 12000.00, 12030.00",
        "STANDARD, 0.00,     0.00"
    })
    void faiz_tamSayiSonucluOrnekler_dogru(String tur, double bakiye, double beklenen) {
        Account hesap = accountService.createAccount("Faiz", tur, bakiye);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(beklenen, sonuc.getBalance(), DELTA);
    }

    @Tag("hata")
    @ParameterizedTest(name = "FZ-H | {0} bakiye={1} -> yeni bakiye={2} (R-8.3, Rapor: H-12)")
    @CsvSource({
        "STANDARD, 1000.00, 1002.50",
        "PREMIUM,  1000.00, 1004.17",
        "PREMIUM,  2500.50, 2510.92"
    })
    void faiz_belgedekiOrnekler_dogruHesaplanmali(String tur, double bakiye, double beklenen) {
        Account hesap = accountService.createAccount("Faiz", tur, bakiye);

        Account sonuc = accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(beklenen, sonuc.getBalance(), DELTA);
    }

    @Test
    @DisplayName("FZ-04 | R-8.1: FROZEN hesaba faiz uygulanmaz")
    void faiz_dondurulmusHesap_reddedilir() {
        Account hesap = accountService.createAccount("Faiz", "PREMIUM", 1000.0);
        accountService.freezeAccount(hesap.getAccountNumber());

        assertThrows(InvalidAccountStateException.class,
                () -> accountService.calculateInterest(hesap.getAccountNumber()));
        assertEquals(1000.0, accountService.getAccount(hesap.getAccountNumber()).getBalance(), DELTA);
    }

    @Test
    @DisplayName("TX-01 | R-2.6/R-3.7/§6: başarılı işlemler SUCCESS kaydı ve doğru balanceAfter üretir")
    void islemKaydi_basariliIslemler() {
        Account hesap = accountService.createAccount("Kayıt", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        accountService.withdraw(hesap.getAccountNumber(), 200.0);

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());

        assertEquals(2, gecmis.size());
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(1300.0, gecmis.get(0).getBalanceAfter(), DELTA);
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
        assertEquals(1500.0, gecmis.get(1).getBalanceAfter(), DELTA);
        assertTrue(gecmis.stream().allMatch(t -> t.getStatus() == TransactionStatus.SUCCESS));
    }

    @Test
    @DisplayName("TX-02 | R-4.7: başarılı transfer iki hesap için de TRANSFER/SUCCESS kaydı üretir")
    void islemKaydi_transferIkiKayit() {
        Account kaynak = accountService.createAccount("Kayıt", "STANDARD", 1000.0);
        Account hedef = accountService.createAccount("Kayıt", "STANDARD", 0.0);

        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 300.0);

        Transaction giden = accountService.getTransactionHistory(kaynak.getAccountNumber()).get(0);
        Transaction gelen = accountService.getTransactionHistory(hedef.getAccountNumber()).get(0);
        assertEquals(TransactionType.TRANSFER, giden.getType());
        assertEquals(700.0, giden.getBalanceAfter(), DELTA);
        assertEquals(TransactionType.TRANSFER, gelen.getType());
        assertEquals(300.0, gelen.getBalanceAfter(), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("TX-03 | R-2.7: reddedilen yatırma DEPOSIT/FAILED kaydı oluşturmalı (Rapor: H-03)")
    void islemKaydi_reddedilenYatirma_failedKaydiOlusmali() {
        Account hesap = accountService.createAccount("Kayıt", "STANDARD", 100.0);
        assertThrows(RuntimeException.class, () -> accountService.deposit(hesap.getAccountNumber(), 20_000.0));

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());

        assertEquals(1, gecmis.size(), "FAILED kaydı bekleniyordu");
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(100.0, gecmis.get(0).getBalanceAfter(), DELTA);
    }

    @Test
    @Tag("hata")
    @DisplayName("TX-04 | R-3.8: reddedilen çekim WITHDRAWAL/FAILED kaydı oluşturmalı (Rapor: H-03)")
    void islemKaydi_reddedilenCekim_failedKaydiOlusmali() {
        Account hesap = accountService.createAccount("Kayıt", "STANDARD", 100.0);
        assertThrows(RuntimeException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 500.0));

        List<Transaction> gecmis = accountService.getTransactionHistory(hesap.getAccountNumber());

        assertEquals(1, gecmis.size(), "FAILED kaydı bekleniyordu");
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
    }

    @Test
    @DisplayName("TX-05 | §6: dondurma/çözme işlem kaydı oluşturmaz")
    void islemKaydi_dondurmaKayitOlusturmaz() {
        Account hesap = accountService.createAccount("Kayıt", "STANDARD", 100.0);
        accountService.freezeAccount(hesap.getAccountNumber());
        accountService.unfreezeAccount(hesap.getAccountNumber());

        assertTrue(accountService.getTransactionHistory(hesap.getAccountNumber()).isEmpty());
    }
}
