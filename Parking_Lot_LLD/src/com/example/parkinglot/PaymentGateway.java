package src.com.example.parkinglot;

/** Implementations must deduplicate charges by idempotencyKey. */
public interface PaymentGateway {
    PaymentResult charge(String idempotencyKey, long amountInPaise);
}
