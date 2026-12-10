package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akışı test edin.
 * Endpoint ve durum kodları için docs/API.md ve GEREKSINIMLER §7 belgelerine bakın.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private String hesapAc(String tur, double bakiye) throws Exception {
        String json = mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Entegrasyon\",\"accountType\":\"" + tur
                                + "\",\"initialBalance\":" + bakiye + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.accountNumber");
    }

    private void tutarIstegi(String no, String islem, double tutar, int beklenenKod) throws Exception {
        mockMvc.perform(post("/api/accounts/{no}/" + islem, no).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":" + tutar + "}"))
                .andExpect(status().is(beklenenKod));
    }

    // ---------------- POST /api/accounts ----------------

    @Test
    @DisplayName("API-01 | POST /api/accounts geçerli istek -> 201 ve hesap gövdesi")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ayşe Yılmaz\",\"accountType\":\"STANDARD\",\"initialBalance\":1000.0}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.ownerName").value("Ayşe Yılmaz"))
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.accountType").value("STANDARD"));
    }

    @Test
    @DisplayName("API-02 | POST /api/accounts boş ad -> 400 ve §7 hata formatı")
    void createAccount_bosAd_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"  \",\"accountType\":\"STANDARD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/accounts"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("API-03 | POST /api/accounts bozuk JSON -> 400")
    void createAccount_bozukJson_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("{\"ownerName\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-04 | POST /api/accounts negatif başlangıç bakiyesi -> 400 (R-1.4, H-01)")
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ali\",\"accountType\":\"STANDARD\",\"initialBalance\":-1}"))
                .andExpect(status().isBadRequest());
    }

    // ---------------- GET /api/accounts, GET /api/accounts/{no} ----------------

    @Test
    @DisplayName("API-05 | GET /api/accounts -> 200 ve dizi")
    void getAll_200Donmeli() throws Exception {
        hesapAc("STANDARD", 10.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("API-06 | GET /api/accounts/{no} mevcut hesap -> 200 (R-10.1)")
    void getAccount_mevcut_200Donmeli() throws Exception {
        String no = hesapAc("PREMIUM", 50.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no))
                .andExpect(jsonPath("$.accountType").value("PREMIUM"));
    }

    @Test
    @Tag("hata")
    @DisplayName("API-07 | GET /api/accounts/{no} olmayan hesap -> 404 (R-10.2, H-14)")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}", "1000000000"))
                .andExpect(status().isNotFound());
    }

    // ---------------- deposit ----------------

    @Test
    @DisplayName("API-08 | deposit aktif hesap -> 200 ve güncel bakiye")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":500.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1500.0));
    }

    @Test
    @DisplayName("API-09 | deposit hata kodları: eksik tutar 400, olmayan hesap 404, FROZEN 409, limit 422")
    void deposit_hataKodlari() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        tutarIstegi(no, "deposit", -5, 400);
        tutarIstegi("1000000000", "deposit", 10, 404);
        tutarIstegi(no, "deposit", 10_000.01, 422);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        tutarIstegi(no, "deposit", 10, 409);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-10 | deposit tutar 0 -> 400 (R-2.2, H-02)")
    void deposit_sifirTutar_400Donmeli() throws Exception {
        tutarIstegi(hesapAc("STANDARD", 100.0), "deposit", 0, 400);
    }

    // ---------------- withdraw ----------------

    @Test
    @DisplayName("API-11 | withdraw -> 200; yetersiz bakiye 422; günlük limit 422; tutar 0 -> 400")
    void withdraw_kodlar() throws Exception {
        String no = hesapAc("STANDARD", 9000.0);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":200.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(8800.0));
        tutarIstegi(no, "withdraw", 9000, 422);
        tutarIstegi(no, "withdraw", 4800.01, 422);
        tutarIstegi(no, "withdraw", 0, 400);
        tutarIstegi("1000000000", "withdraw", 10, 404);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-12 | withdraw FROZEN hesap -> 409 (R-3.3, H-04)")
    void withdraw_dondurulmus_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        tutarIstegi(no, "withdraw", 100, 409);
    }

    // ---------------- freeze / unfreeze / close ----------------

    @Test
    @DisplayName("API-13 | freeze/unfreeze/close başarılı -> 200 ve yeni durum")
    void durumEndpointleri_200() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FROZEN"));
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    @DisplayName("API-14 | freeze/unfreeze/close geçersiz durum -> 409, olmayan hesap -> 404")
    void durumEndpointleri_hatalar() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/accounts/{no}/close", no)).andExpect(status().isOk());
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/accounts/{no}/close", no)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/accounts/{no}/freeze", "1000000000")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", "1000000000")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/accounts/{no}/close", "1000000000")).andExpect(status().isNotFound());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-15 | close bakiyeli hesap -> 409 (R-7.2, H-11)")
    void close_bakiyeliHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 250.0);
        mockMvc.perform(post("/api/accounts/{no}/close", no)).andExpect(status().isConflict());
    }

    // ---------------- interest / transactions ----------------

    @Test
    @DisplayName("API-16 | interest -> 200; FROZEN -> 409; olmayan -> 404")
    void interest_kodlar() throws Exception {
        String no = hesapAc("STANDARD", 12000.0);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12030.0));
        mockMvc.perform(post("/api/accounts/{no}/freeze", no)).andExpect(status().isOk());
        mockMvc.perform(post("/api/accounts/{no}/interest", no)).andExpect(status().isConflict());
        mockMvc.perform(post("/api/accounts/{no}/interest", "1000000000")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("API-17 | transactions -> 200, en yeni ilk sırada; olmayan -> 404")
    void transactions_kodlar() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        tutarIstegi(no, "deposit", 500, 200);
        tutarIstegi(no, "withdraw", 200, 200);
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("WITHDRAWAL"))
                .andExpect(jsonPath("$[0].balanceAfter").value(1300.0))
                .andExpect(jsonPath("$[1].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[1].status").value("SUCCESS"));
        mockMvc.perform(get("/api/accounts/{no}/transactions", "1000000000")).andExpect(status().isNotFound());
    }
}
