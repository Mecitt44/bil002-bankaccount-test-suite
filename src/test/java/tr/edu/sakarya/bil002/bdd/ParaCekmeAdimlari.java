package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * para_cekme.feature, faiz.feature ve islem_gecmisi.feature işlem adımları.
 */
public class ParaCekmeAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private String no() {
        return baglam.getHesap().getAccountNumber();
    }

    @When("hesaptan {double} TL çekilir")
    public void cekilir(double tutar) {
        accountService.withdraw(no(), tutar);
    }

    @When("hesaptan {double} TL çekilmeye çalışılır")
    public void cekilmeyeCalisilir(double tutar) {
        baglam.dene(() -> accountService.withdraw(no(), tutar));
    }

    @Then("çekimin sonucu {string} olmalı")
    public void cekiminSonucu(String sonuc) {
        if ("başarılı".equals(sonuc)) {
            assertNull(baglam.getHata(), "Çekimin başarılı olması bekleniyordu");
        } else {
            assertEquals(LimitExceededException.class, baglam.getHata() == null ? null : baglam.getHata().getClass(),
                    "Çekimin günlük limit nedeniyle reddedilmesi bekleniyordu");
        }
    }

    @When("hesaba aylık faiz uygulanır")
    public void faizUygulanir() {
        accountService.calculateInterest(no());
    }

    @When("hesaba aylık faiz uygulanmaya çalışılır")
    public void faizUygulanmayaCalisilir() {
        baglam.dene(() -> accountService.calculateInterest(no()));
    }

    @When("hesaba {double} TL yatırılıp ardından {double} TL çekilir")
    public void yatirilipCekilir(double yatir, double cek) {
        accountService.deposit(no(), yatir);
        accountService.withdraw(no(), cek);
    }

    @When("hesaba {string} işlemi {double} TL ile denenir")
    public void islemDenenir(String islem, double tutar) {
        if ("yatırma".equals(islem)) {
            baglam.dene(() -> accountService.deposit(no(), tutar));
        } else {
            baglam.dene(() -> accountService.withdraw(no(), tutar));
        }
    }
}
