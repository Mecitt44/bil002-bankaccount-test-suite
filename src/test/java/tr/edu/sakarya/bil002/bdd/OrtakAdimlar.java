package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Birden fazla feature dosyasında kullanılan ortak adımlar.
 */
public class OrtakAdimlar {

    private static final double DELTA = 0.001;

    @Autowired
    private AccountService accountService;

    @Autowired
    private SenaryoBaglami baglam;

    private Account guncel() {
        return accountService.getAccount(baglam.getHesap().getAccountNumber());
    }

    private List<Transaction> gecmis() {
        return accountService.getTransactionHistory(baglam.getHesap().getAccountNumber());
    }

    @Given("{string} türünde {double} TL bakiyeli aktif bir hesap var")
    public void aktifHesapVar(String tur, double bakiye) {
        baglam.setHesap(accountService.createAccount("BDD Müşteri", tur, bakiye));
    }

    @Given("hesap dondurulur")
    public void hesapDondurulur() {
        accountService.freezeAccount(baglam.getHesap().getAccountNumber());
    }

    @Then("hesap bakiyesi {double} TL olmalı")
    public void hesapBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, guncel().getBalance(), DELTA);
    }

    @Then("hesap {string} durumda olmalı")
    public void hesapDurumdaOlmali(String durum) {
        assertEquals(durum, guncel().getStatus().name());
    }

    @Then("işlem {string} hatasıyla reddedilmeli")
    public void islemHatasiylaReddedilmeli(String tur) {
        Exception hata = baglam.getHata();
        assertNotNull(hata, "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
        switch (tur) {
            case "geçersiz girdi":
                assertTrue(hata instanceof IllegalArgumentException, "Beklenen 400, gelen: " + hata);
                break;
            case "hesap durumu":
                assertTrue(hata instanceof InvalidAccountStateException, "Beklenen 409, gelen: " + hata);
                break;
            case "yetersiz bakiye veya limit":
                assertTrue(hata instanceof InsufficientBalanceException || hata instanceof LimitExceededException,
                        "Beklenen 422, gelen: " + hata);
                break;
            default:
                throw new IllegalArgumentException("Bilinmeyen hata türü: " + tur);
        }
    }

    @Then("işlem geçmişinin en üstünde {string} kaydı olmalı")
    public void enUsttekiKayit(String tip) {
        List<Transaction> liste = gecmis();
        assertTrue(!liste.isEmpty(), "İşlem geçmişi boş");
        assertEquals(tip, liste.get(0).getType().name());
    }

    @Then("işlem geçmişinin en üstünde {string} tipinde {string} kaydı olmalı")
    public void enUsttekiKayitDurumlu(String tip, String durum) {
        List<Transaction> liste = gecmis();
        assertTrue(!liste.isEmpty(), "İşlem geçmişi boş; " + tip + "/" + durum + " kaydı bekleniyordu");
        assertEquals(tip, liste.get(0).getType().name());
        assertEquals(durum, liste.get(0).getStatus().name());
    }

    @Then("işlem geçmişinde {int} kayıt olmalı")
    public void islemSayisi(int adet) {
        assertEquals(adet, gecmis().size());
    }

    @Then("en üstteki kaydın işlem sonrası bakiyesi {double} TL olmalı")
    public void enUstBalanceAfter(double beklenen) {
        assertEquals(beklenen, gecmis().get(0).getBalanceAfter(), DELTA);
    }

    @Then("hesabın işlem geçmişi boş olmalı")
    public void gecmisBos() {
        assertTrue(gecmis().isEmpty());
    }
}
