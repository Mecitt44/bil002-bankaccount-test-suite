package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Entegrasyon testleri — /api/transactions uç noktaları.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String hesapAc(double bakiye) throws Exception {
        String json = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Transfer\",\"accountType\":\"STANDARD\",\"initialBalance\":"
                                + bakiye + "}"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.accountNumber");
    }

    private ResultActions transfer(String body) throws Exception {
        return mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private static String govde(String from, String to, double tutar) {
        return "{\"fromAccount\":\"" + from + "\",\"toAccount\":\"" + to + "\",\"amount\":" + tutar + "}";
    }

    @Test
    @DisplayName("API-18 | transfer başarılı -> 200 ve mesaj gövdesi; bakiyeler güncellenir")
    void transfer_basarili_200() throws Exception {
        String a = hesapAc(1000.0);
        String b = hesapAc(0.0);

        transfer(govde(a, b, 250.0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(a))
                .andExpect(jsonPath("$.toAccount").value(b))
                .andExpect(jsonPath("$.amount").value(250.0));
        mockMvc.perform(get("/api/accounts/{no}", a)).andExpect(jsonPath("$.balance").value(750.0));
        mockMvc.perform(get("/api/accounts/{no}", b)).andExpect(jsonPath("$.balance").value(250.0));
    }

    @Test
    @DisplayName("API-19 | transfer hata kodları: eksik alan/0 tutar 400, olmayan 404, yetersiz 422, kaynak FROZEN 409")
    void transfer_hataKodlari() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);

        transfer("{\"fromAccount\":\"" + a + "\",\"amount\":10}").andExpect(status().isBadRequest());
        transfer(govde(a, b, 0)).andExpect(status().isBadRequest());
        transfer(govde(a, "1000000000", 10)).andExpect(status().isNotFound());
        transfer(govde(a, b, 100.01)).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(post("/api/accounts/{no}/freeze", a)).andExpect(status().isOk());
        transfer(govde(a, b, 10)).andExpect(status().isConflict());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-20 | transfer hedef FROZEN -> 409 (R-4.3, H-08)")
    void transfer_hedefDondurulmus_409() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", b)).andExpect(status().isOk());

        transfer(govde(a, b, 10)).andExpect(status().isConflict());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-21 | transfer aynı hesap -> 400 (R-4.4, H-09)")
    void transfer_ayniHesap_400() throws Exception {
        String a = hesapAc(100.0);

        transfer(govde(a, a, 10)).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("API-22 | GET /api/transactions/{no} -> 200 (alternatif yol); olmayan -> 404")
    void gecmisAlternatifYol() throws Exception {
        String a = hesapAc(100.0);
        String b = hesapAc(0.0);
        transfer(govde(a, b, 40)).andExpect(status().isOk());

        mockMvc.perform(get("/api/transactions/{no}", b))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("TRANSFER"))
                .andExpect(jsonPath("$[0].balanceAfter").value(40.0));
        mockMvc.perform(get("/api/transactions/{no}", "1000000000")).andExpect(status().isNotFound());
    }
}
