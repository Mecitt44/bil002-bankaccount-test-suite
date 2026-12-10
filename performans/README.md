# Performans ve eşzamanlılık testi (JMeter)

Test planı: `bankaccount-yuk-testi.jmx`. Thread grupları sırayla çalışır:

| Grup | Ne yapar |
|---|---|
| 0 - Hazırlık | Hesap A (PREMIUM, 0 TL), B ve C (STANDARD, 1000 TL) açar |
| 1 - Eşzamanlı yatırma | `users` (50) kullanıcı, `duration` (60 sn) boyunca **aynı hesaba** 10 TL yatırır + bakiye sorgular |
| 2 - Eşzamanlı transfer | 20 kullanıcı, 30 sn: B→C ve C→B 1'er TL transfer |
| 3 - Tutarlılık kontrolü | A: bakiye = başarılı DEPOSIT sayısı × 10 mu? B + C = 2000 mi? |

Parametreler (`-J` ile JMeter'e, `-D` ile Maven'a): `protocol`, `host`, `port`, `basePath`, `users`, `duration`, `thinkTime` (ms, varsayılan 500).

## Çalıştırma

Yerel (uygulama `mvn spring-boot:run` ile açıkken):

```bash
mvn -f performans/pom.xml verify
```

Canlı servis (`TOKEN` yerine kendi token'ınız; repoya yazmayın):

```bash
mvn -f performans/pom.xml verify -Dprotocol=https -Dhost=lab.mykucukkara.com -Dport=443 -DbasePath=/s/TOKEN
```

JMeter GUI ile: dosyayı açın, *HTTP Request Defaults* yerine `-Jhost=... -JbasePath=/s/TOKEN` parametreleriyle `jmeter -n -t bankaccount-yuk-testi.jmx -l sonuc.csv -e -o rapor/` çalıştırın.

Sonuçlar: `target/jmeter/results/*.csv`, HTML rapor: `target/jmeter/reports/`. Kalıcı kopyalar `sonuclar/` altındadır.
