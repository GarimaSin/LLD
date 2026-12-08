package src.com.example.parkinglot;

import java.util.Objects;

public final class PaymentResult {
    private final String transactionId;
    private final long amountInPaise;

    public PaymentResult(String transactionId, long amountInPaise) {
        this.transactionId = Objects.requireNonNull(transactionId, "Transaction ID required");
        if (amountInPaise < 0) throw new IllegalArgumentException("Negative payment");
        this.amountInPaise = amountInPaise;
    }

    public String getTransactionId() { return transactionId; }
    public long getAmountInPaise() { return amountInPaise; }
}
