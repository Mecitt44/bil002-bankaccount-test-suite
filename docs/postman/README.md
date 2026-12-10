# Postman koleksiyonu

| Dosya | Açıklama |
|---|---|
| `bankaccount.postman_collection.json` | 35 istek, 4 klasör (Hesaplar, Para işlemleri, Transfer, Hesap durumu). Her istekte `pm.test(...)` doğrulamaları var. |
| `BIL002-Yerel.postman_environment.json` | `baseUrl = http://localhost:8080` |
| `BIL002-Canli.postman_environment.json` | `baseUrl = https://lab.mykucukkara.com/s/TOKEN_BURAYA` (token Postman'de girilir, repoya yazılmaz) |
| `yerel-calistirma-raporu.html` | Koleksiyonun yerelde çalıştırılma raporu (newman + htmlextra) |

- Hesap numaraları istekler arasında `hesapNo`, `hesapNo2`, `hesapNo3` ortam değişkenleriyle taşınır.
- Adı `[HATA H-xx]` ile başlayan isteklerin doğrulamaları kasıtlı bir hatayı gösterir; kırmızı olmaları beklenir.

Komut satırından çalıştırma:

```bash
npx newman run bankaccount.postman_collection.json -e BIL002-Yerel.postman_environment.json
```
