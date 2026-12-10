package tr.edu.sakarya.bil002.tdd;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * TDD — Yeni özellik: GET /api/accounts/{accountNumber}/summary.
 * Toplam yatırılan (başarılı DEPOSIT), toplam çekilen (başarılı WITHDRAWAL) ve işlem sayısını döndürür.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HesapOzetiTddTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Test
    @DisplayName("TDD-01 | özet: yatırma ve çekim toplamları ile işlem sayısı döner")
    void ozet_yatirmaVeCekimToplamlari() throws Exception {
        Account hesap = accountService.createAccount("Özet", "STANDARD", 1000.0);
        accountService.deposit(hesap.getAccountNumber(), 500.0);
        accountService.deposit(hesap.getAccountNumber(), 250.0);
        accountService.withdraw(hesap.getAccountNumber(), 300.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(hesap.getAccountNumber()))
                .andExpect(jsonPath("$.totalDeposited").value(750.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(300.0))
                .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    @DisplayName("TDD-02 | özet: hiç işlemi olmayan hesapta toplamlar 0")
    void ozet_islemYok_sifirlar() throws Exception {
        Account hesap = accountService.createAccount("Özet", "PREMIUM", 100.0);

        mockMvc.perform(get("/api/accounts/{no}/summary", hesap.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    @DisplayName("TDD-03 | özet: transfer ve faiz, yatırma/çekim toplamlarına girmez ama işlem sayısına girer")
    void ozet_transferVeFaizToplamlaraGirmez() throws Exception {
        Account kaynak = accountService.createAccount("Özet", "STANDARD", 1200.0);
        Account hedef = accountService.createAccount("Özet", "STANDARD", 0.0);
        accountService.transfer(kaynak.getAccountNumber(), hedef.getAccountNumber(), 200.0);
        accountService.calculateInterest(kaynak.getAccountNumber());

        mockMvc.perform(get("/api/accounts/{no}/summary", kaynak.getAccountNumber()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDeposited").value(0.0))
                .andExpect(jsonPath("$.totalWithdrawn").value(0.0))
                .andExpect(jsonPath("$.transactionCount").value(2));
    }

    @Test
    @DisplayName("TDD-04 | özet: olmayan hesap -> 404")
    void ozet_olmayanHesap_404() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/summary", "1000000001"))
                .andExpect(status().isNotFound());
    }
}
