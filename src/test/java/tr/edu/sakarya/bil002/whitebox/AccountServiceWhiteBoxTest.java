package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: kaynak kodu inceleyerek dal kapsama (branch coverage) hedeflenir.
 * Her test, AccountService içindeki belirli bir if/else dalını hedefler (yorumlarda belirtilmiştir).
 * Kapsama raporu: mvn test → target/site/jacoco/index.html
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    private double bakiye(Account hesap) {
        return accountService.getAccount(hesap.getAccountNumber()).getBalance();
    }

    // ---- calculateInterest: PREMIUM.equals(type) ? 5 : 3 ----

    @Test
    @DisplayName("WB-01 | calculateInterest: STANDARD dalı (oran %3)")
    void calculateInterest_standartHesap_dogruFaiz() {
        Account hesap = accountService.createAccount("Beyaz", "STANDARD", 2400.0);

        accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(2406.0, bakiye(hesap), DELTA);
    }

    @Test
    @DisplayName("WB-02 | calculateInterest: PREMIUM dalı (oran %5)")
    void calculateInterest_premiumHesap_dogruFaiz() {
        Account hesap = accountService.createAccount("Beyaz", "PREMIUM", 2400.0);

        accountService.calculateInterest(hesap.getAccountNumber());

        assertEquals(2410.0, bakiye(hesap), DELTA);
    }

    // ---- checkDailyWithdrawalLimit: PREMIUM / STANDARD dalları, limit aşıldı / aşılmadı ----

    @Test
    @DisplayName("WB-03 | checkDailyWithdrawalLimit: STANDARD dalı, total > limit -> exception")
    void withdraw_gunlukLimitKontrol_standart() {
        Account hesap = accountService.createAccount("Beyaz", "STANDARD", 9000.0);
        accountService.withdraw(hesap.getAccountNumber(), 4000.0);

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 1000.01));
        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 1000.0));
    }

    @Test
    @DisplayName("WB-04 | checkDailyWithdrawalLimit: PREMIUM dalı, total < limit ve total > limit")
    void withdraw_gunlukLimitKontrol_premium() {
        Account hesap = accountService.createAccount("Beyaz", "PREMIUM", 30_000.0);
        accountService.withdraw(hesap.getAccountNumber(), 15_000.0);

        assertThrows(LimitExceededException.class, () -> accountService.withdraw(hesap.getAccountNumber(), 5_000.01));
        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 4_999.0));
    }

    // ---- null tutar dalları (amount == null || ...) ----

    @Test
    @DisplayName("WB-05 | deposit/withdraw/transfer: amount == null dalı -> IllegalArgumentException")
    void nullTutar_dallari() {
        Account a = accountService.createAccount("Beyaz", "STANDARD", 100.0);
        Account b = accountService.createAccount("Beyaz", "STANDARD", 100.0);

        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(a.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(a.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), null));
        assertThrows(IllegalArgumentException.class,
                () -> accountService.transfer(a.getAccountNumber(), b.getAccountNumber(), 0.0));
        assertEquals(100.0, bakiye(a), DELTA);
    }

    // ---- transfer: source.getBalance() < amount dalı ----

    @Test
    @DisplayName("WB-06 | transfer: yetersiz bakiye dalı ve tam bakiye (R-4.5) sınırı")
    void transfer_bakiyeDallari() {
        Account kaynak = accountService.createAccount("Beyaz", "STANDARD", 500.0);
        Account hedef = accountService.createAccount("Beyaz", "STANDARD", 0.0);

        assertThrows(InsufficientBalanceException.class,
                () -> accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 500.01));
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 500.0);

        assertEquals(0.0, bakiye(kaynak), DELTA);
        assertEquals(500.0, bakiye(hedef), DELTA);
    }

    // ---- Kod incelemesiyle bulunan hatalar ----

    @Test
    @Tag("hata")
    @DisplayName("WB-07 | G-6/§3: önceki günlerin çekimleri günlük limite dahil edilmemeli (Rapor: H-07)")
    void withdraw_oncekiGunCekimleri_limiteDahilEdilmemeli() {
        // getDailyWithdrawalTotal() tarih filtresi uygulamıyor. Dünkü bir çekimi doğrudan
        // depoya yazarak zamanı kontrol ediyoruz (testte gerçekten bir gün beklenemez).
        Account hesap = accountService.createAccount("Beyaz", "STANDARD", 9000.0);
        Transaction dunku = new Transaction(hesap.getAccountNumber(), TransactionType.WITHDRAWAL, 4000.0,
                9000.0, "Dünkü çekim", TransactionStatus.SUCCESS);
        dunku.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dunku);

        assertDoesNotThrow(() -> accountService.withdraw(hesap.getAccountNumber(), 2000.0),
                "Bugün hiç çekim yapılmadı; 2.000 TL günlük 5.000 TL limitine takılmamalı");
    }

    @Test
    @Tag("hata")
    @DisplayName("WB-08 | R-1.5: rastgele üretici aynı numarayı verse de hesap numaraları benzersiz olmalı (Rapor: H-13)")
    void createAccount_ayniNumaraUretilirse_benzersizlikKorunmali() {
        // generateAccountNumber() çakışma kontrolü yapmıyor; accountNumber sütununda unique kısıtı da yok.
        // Üreticiyi önce iki kez aynı, sonra farklı değer döndürecek şekilde değiştiriyoruz.
        Object hedef = AopTestUtils.getTargetObject(accountService);
        Object orijinal = ReflectionTestUtils.getField(hedef, "random");
        ReflectionTestUtils.setField(hedef, "random", new SiraliRandom(123_456_789L, 123_456_789L, 987_654_321L));
        try {
            Account a = accountService.createAccount("Çakışma", "STANDARD", 0.0);
            Account b = accountService.createAccount("Çakışma", "STANDARD", 0.0);

            assertNotEquals(a.getAccountNumber(), b.getAccountNumber());
        } finally {
            ReflectionTestUtils.setField(hedef, "random", orijinal);
        }
    }

    /** Önceden belirlenen değerleri sırayla döndüren, sonra normal davranan Random. */
    private static final class SiraliRandom extends Random {
        private final Deque<Long> degerler = new ArrayDeque<>();

        SiraliRandom(Long... sira) {
            for (Long d : sira) {
                degerler.add(d);
            }
        }

        @Override
        public long nextLong(long bound) {
            Long d = degerler.poll();
            return d != null ? d : super.nextLong(bound);
        }
    }
}
