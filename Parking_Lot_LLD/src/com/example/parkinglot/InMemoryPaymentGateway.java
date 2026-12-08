package src.com.example.parkinglot;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Demo-only payment gateway. Use a real provider in production. */
public final class InMemoryPaymentGateway implements PaymentGateway {
    private final ConcurrentHashMap<String, PaymentResult> charged =
            new ConcurrentHashMap<String, PaymentResult>();

    @Override
    public PaymentResult charge(String idempotencyKey, long amountInPaise) {
        Objects.requireNonNull(idempotencyKey, "Idempotency key is required");
        if (amountInPaise < 0) throw new IllegalArgumentException("Negative charge");
        PaymentResult existing = charged.get(idempotencyKey);
        if (existing != null) return requireSameAmount(existing, amountInPaise);
        PaymentResult attempt = new PaymentResult(UUID.randomUUID().toString(), amountInPaise);
        PaymentResult prior = charged.putIfAbsent(idempotencyKey, attempt);
        return prior == null ? attempt : requireSameAmount(prior, amountInPaise);
    }

    private PaymentResult requireSameAmount(PaymentResult result, long amountInPaise) {
        if (result.getAmountInPaise() != amountInPaise) {
            throw new IllegalStateException("Idempotency key reused with another amount");
        }
        return result;
    }

    public int getUniqueChargeCount() { return charged.size(); }
}
