package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * transfer.feature adımları.
 */
public class TransferAdimlari {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private String no(String ad) {
        return baglam.hesap(ad).getAccountNumber();
    }

    @Given("{string} türünde {double} TL bakiyeli {string} hesabı var")
    public void adliHesapVar(String tur, double bakiye, String ad) {
        baglam.hesapEkle(ad, accountService.createAccount("BDD " + ad, tur, bakiye));
    }

    @Given("{string} hesabı dondurulmuş")
    public void hesabiDondurulmus(String ad) {
        if (!"hiçbiri".equals(ad)) {
            accountService.freezeAccount(no(ad));
        }
    }

    @When("{string} hesabından {string} hesabına {double} TL transfer edilir")
    public void transferEdilir(String gonderen, String alan, double tutar) {
        accountService.transfer(no(gonderen), no(alan), tutar);
    }

    @When("{string} hesabından {string} hesabına {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(String gonderen, String alan, double tutar) {
        baglam.dene(() -> accountService.transfer(no(gonderen), no(alan), tutar));
    }

    @Then("transfer reddedilmeli")
    public void transferReddedilmeli() {
        assertNotNull(baglam.getHata(), "Transferin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("{string} hesabının bakiyesi {double} TL olmalı")
    public void adliHesapBakiyesi(String ad, double beklenen) {
        assertEquals(beklenen, accountService.getAccount(no(ad)).getBalance(), DELTA);
    }

    @Then("iki hesabın da geçmişinde {string} kaydı olmalı")
    public void ikiHesaptaKayit(String tip) {
        assertEquals(tip, accountService.getTransactionHistory(no("kaynak")).get(0).getType().name());
        assertEquals(tip, accountService.getTransactionHistory(no("hedef")).get(0).getType().name());
    }
}
