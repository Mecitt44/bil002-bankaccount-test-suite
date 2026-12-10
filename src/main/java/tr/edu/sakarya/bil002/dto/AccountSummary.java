package tr.edu.sakarya.bil002.dto;

/**
 * Hesap özeti yanıtı: başarılı yatırma/çekim toplamları ve toplam işlem sayısı.
 */
public record AccountSummary(String accountNumber, double totalDeposited, double totalWithdrawn,
                             int transactionCount) {
}
