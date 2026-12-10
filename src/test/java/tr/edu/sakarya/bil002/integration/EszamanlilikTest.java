package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Eşzamanlılık testleri: JMeter ile canlı/yerel serviste görülen tutarsızlıkların JUnit ile tekrarı.
 * Aynı hesap üzerinde paralel işlemler yapılır, sonunda bakiye tutarlılığı kontrol edilir.
 */
@SpringBootTest
class EszamanlilikTest {

    private static final int IS_PARCACIGI = 16;
    private static final int ISLEM_SAYISI = 40;
    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    private void paralelCalistir(Runnable islem, AtomicInteger basarili) throws Exception {
        ExecutorService havuz = Executors.newFixedThreadPool(IS_PARCACIGI);
        CountDownLatch baslat = new CountDownLatch(1);
        List<Future<?>> isler = new ArrayList<>();
        for (int t = 0; t < IS_PARCACIGI; t++) {
            isler.add(havuz.submit(() -> {
                baslat.await();
                for (int i = 0; i < ISLEM_SAYISI; i++) {
                    try {
                        islem.run();
                        basarili.incrementAndGet();
                    } catch (RuntimeException e) {
                        // reddedilen/başarısız istek: sayılmaz
                    }
                }
                return null;
            }));
        }
        baslat.countDown();
        for (Future<?> is : isler) {
            is.get(60, TimeUnit.SECONDS);
        }
        havuz.shutdown();
    }

    @Test
    @Tag("hata")
    @DisplayName("EZ-01 | R-2.5/G-5: eşzamanlı yatırmalarda bakiye = başarılı yatırma x tutar olmalı (Rapor: H-15)")
    void eszamanliYatirma_kayipGuncellemeOlmamali() throws Exception {
        Account hesap = accountService.createAccount("Eşzamanlı", "PREMIUM", 0.0);
        AtomicInteger basarili = new AtomicInteger();

        paralelCalistir(() -> accountService.deposit(hesap.getAccountNumber(), 10.0), basarili);

        double bakiye = accountService.getAccount(hesap.getAccountNumber()).getBalance();
        assertEquals(basarili.get() * 10.0, bakiye, DELTA,
                basarili.get() + " başarılı yatırma yapıldı; kaybolan tutar = " + (basarili.get() * 10.0 - bakiye));
    }

    @Test
    @Tag("hata")
    @DisplayName("EZ-02 | G-5/R-4.6: eşzamanlı ters yönlü transferlerde toplam para korunmalı (Rapor: H-16)")
    void eszamanliTransfer_toplamKorunmali() throws Exception {
        Account b = accountService.createAccount("Eşzamanlı B", "STANDARD", 1000.0);
        Account c = accountService.createAccount("Eşzamanlı C", "STANDARD", 1000.0);
        AtomicInteger sayac = new AtomicInteger();
        AtomicInteger basarili = new AtomicInteger();

        paralelCalistir(() -> {
            if (sayac.incrementAndGet() % 2 == 0) {
                accountService.transfer(b.getAccountNumber(), c.getAccountNumber(), 1.0);
            } else {
                accountService.transfer(c.getAccountNumber(), b.getAccountNumber(), 1.0);
            }
        }, basarili);

        double toplam = accountService.getAccount(b.getAccountNumber()).getBalance()
                + accountService.getAccount(c.getAccountNumber()).getBalance();
        assertEquals(2000.0, toplam, DELTA, "B + C toplamı korunmadı");
    }
}
