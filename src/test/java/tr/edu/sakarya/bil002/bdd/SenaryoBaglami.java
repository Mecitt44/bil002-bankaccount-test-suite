package tr.edu.sakarya.bil002.bdd;

import java.util.HashMap;
import java.util.Map;

import io.cucumber.spring.ScenarioScope;
import org.springframework.stereotype.Component;

import tr.edu.sakarya.bil002.model.Account;

/**
 * Bir senaryo boyunca adım sınıfları arasında paylaşılan durum (her senaryoda yeniden oluşturulur).
 */
@Component
@ScenarioScope
public class SenaryoBaglami {

    private final Map<String, Account> hesaplar = new HashMap<>();
    private Account hesap;
    private Exception hata;

    public Account getHesap() {
        return hesap;
    }

    public void setHesap(Account hesap) {
        this.hesap = hesap;
    }

    public Account hesap(String ad) {
        return hesaplar.get(ad);
    }

    public void hesapEkle(String ad, Account hesap) {
        hesaplar.put(ad, hesap);
    }

    public Exception getHata() {
        return hata;
    }

    /** İşlemi çalıştırır; fırlatılan istisnayı bağlama kaydeder. */
    public void dene(Runnable islem) {
        hata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            hata = e;
        }
    }
}
