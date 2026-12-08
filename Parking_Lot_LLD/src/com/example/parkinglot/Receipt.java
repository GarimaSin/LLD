package src.com.example.parkinglot;

import java.time.Instant;
import java.util.Objects;

public final class Receipt {
    private final String id;
    private final String ticketId;
    private final String exitGateId;
    private final Instant exitTime;
    private final long amountInPaise;
    private final String transactionId;

    public Receipt(String id, String ticketId, String exitGateId, Instant exitTime,
                   long amountInPaise, String transactionId) {
        this.id = Objects.requireNonNull(id, "Receipt ID is required");
        this.ticketId = Objects.requireNonNull(ticketId, "Ticket ID is required");
        this.exitGateId = Objects.requireNonNull(exitGateId, "Exit gate ID is required");
        this.exitTime = Objects.requireNonNull(exitTime, "Exit time is required");
        if (amountInPaise < 0) throw new IllegalArgumentException("Negative fee");
        this.amountInPaise = amountInPaise;
        this.transactionId = Objects.requireNonNull(transactionId, "Transaction ID is required");
    }

    public String getId() { return id; }
    public String getTicketId() { return ticketId; }
    public String getExitGateId() { return exitGateId; }
    public Instant getExitTime() { return exitTime; }
    public long getAmountInPaise() { return amountInPaise; }
    public String getTransactionId() { return transactionId; }
}
