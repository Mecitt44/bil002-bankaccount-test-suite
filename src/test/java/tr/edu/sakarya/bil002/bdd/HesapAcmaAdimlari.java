package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_acma.feature adımları.
 */
public class HesapAcmaAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    @When("{string} adına {string} türünde {double} TL ile hesap açılır")
    public void hesapAcilir(String ad, String tur, double bakiye) {
        baglam.setHesap(accountService.createAccount(ad, tur, bakiye));
    }

    @When("{string} adına {string} türünde başlangıç bakiyesi vermeden hesap açılır")
    public void bakiyesizHesapAcilir(String ad, String tur) {
        baglam.setHesap(accountService.createAccount(ad, tur, null));
    }

    @When("{string} adına {string} türünde {double} TL ile hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String ad, String tur, double bakiye) {
        baglam.dene(() -> baglam.setHesap(accountService.createAccount(ad, tur, bakiye)));
    }

    @Then("hesap numarası {int} haneli olmalı")
    public void hesapNumarasiHaneli(int hane) {
        assertTrue(baglam.getHesap().getAccountNumber().matches("[1-9][0-9]{" + (hane - 1) + "}"));
    }
}
