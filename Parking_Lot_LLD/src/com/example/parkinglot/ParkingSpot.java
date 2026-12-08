package src.com.example.parkinglot;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/** CAS on the ticket ID prevents two gates from reserving the same spot. */
public final class ParkingSpot {
    private final String id;
    private final int levelNumber;
    private final SpotType type;
    private final AtomicReference<String> occupyingTicketId = new AtomicReference<String>();

    public ParkingSpot(String id, int levelNumber, SpotType type) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Spot ID must not be blank");
        }
        if (levelNumber < 1) {
            throw new IllegalArgumentException("Level number must be positive");
        }
        this.id = id.trim();
        this.levelNumber = levelNumber;
        this.type = Objects.requireNonNull(type, "Spot type is required");
    }

    public String getId() { return id; }
    public int getLevelNumber() { return levelNumber; }
    public SpotType getType() { return type; }
    public boolean isAvailable() { return occupyingTicketId.get() == null; }

    public boolean canFit(VehicleType vehicleType) {
        Objects.requireNonNull(vehicleType, "Vehicle type is required");
        switch (vehicleType) {
            case BIKE:  return true; // Bike, compact or large spot
            case CAR:   return type == SpotType.COMPACT || type == SpotType.LARGE;
            case TRUCK: return type == SpotType.LARGE;
            default:    throw new IllegalStateException("Unknown vehicle type");
        }
    }

    // Package-private: only the parking service should change occupancy.
    boolean tryReserve(String ticketId) {
        return occupyingTicketId.compareAndSet(null, ticketId);
    }

    boolean release(String ticketId) {
        // The ticket ID is essential: an old exit cannot free a new occupant.
        return occupyingTicketId.compareAndSet(ticketId, null);
    }
}
