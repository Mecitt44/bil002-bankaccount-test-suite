package tr.edu.sakarya.bil002.bdd;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * hesap_durumu.feature adımları.
 */
public class HesapDurumuAdimlari {

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private String no() {
        return baglam.getHesap().getAccountNumber();
    }

    @Given("hesap {string} durumuna getirilmiş")
    public void durumunaGetirilmis(String durum) {
        if ("FROZEN".equals(durum)) {
            accountService.freezeAccount(no());
        } else if ("CLOSED".equals(durum)) {
            accountService.closeAccount(no());
        }
    }

    @When("hesap için {string} işlemi yapılır")
    public void islemYapilir(String olay) {
        uygula(olay);
    }

    @When("hesap için {string} işlemi yapılmaya çalışılır")
    public void islemYapilmayaCalisilir(String olay) {
        baglam.dene(() -> uygula(olay));
    }

    private void uygula(String olay) {
        switch (olay) {
            case "dondur":
                accountService.freezeAccount(no());
                break;
            case "çöz":
                accountService.unfreezeAccount(no());
                break;
            case "kapat":
                accountService.closeAccount(no());
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen olay: " + olay);
        }
    }
}
