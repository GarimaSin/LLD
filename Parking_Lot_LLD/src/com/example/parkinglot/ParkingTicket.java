package src.com.example.parkinglot;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Only the service is allowed to close a ticket, under a per-ticket lock. */
public final class ParkingTicket {
    private final String id;
    private final Vehicle vehicle;
    private final String spotId;
    private final int levelNumber;
    private final String entryGateId;
    private final Instant entryTime;
    private volatile TicketStatus status = TicketStatus.ACTIVE;
    private volatile Receipt receipt;

    ParkingTicket(String id, Vehicle vehicle, ParkingSpot spot,
                  String entryGateId, Instant entryTime) {
        this.id = Objects.requireNonNull(id, "ID is required");
        this.vehicle = Objects.requireNonNull(vehicle, "Vehicle is required");
        Objects.requireNonNull(spot, "Spot is required");
        this.spotId = spot.getId();
        this.levelNumber = spot.getLevelNumber();
        this.entryGateId = Objects.requireNonNull(entryGateId, "Gate is required");
        this.entryTime = Objects.requireNonNull(entryTime, "Entry time is required");
    }

    public String getId() { return id; }
    public Vehicle getVehicle() { return vehicle; }
    public String getSpotId() { return spotId; }
    public int getLevelNumber() { return levelNumber; }
    public String getEntryGateId() { return entryGateId; }
    public Instant getEntryTime() { return entryTime; }
    public TicketStatus getStatus() { return status; }
    public Optional<Receipt> getReceipt() { return Optional.ofNullable(receipt); }

    void close(Receipt receipt) {
        this.receipt = Objects.requireNonNull(receipt, "Receipt is required");
        this.status = TicketStatus.CLOSED;
    }
}
