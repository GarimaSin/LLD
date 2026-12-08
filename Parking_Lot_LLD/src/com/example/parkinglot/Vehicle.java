package src.com.example.parkinglot;

import java.util.Locale;
import java.util.Objects;

public final class Vehicle {
    private final String licensePlate;
    private final VehicleType type;

    public Vehicle(String licensePlate, VehicleType type) {
        if (licensePlate == null || licensePlate.trim().isEmpty()) {
            throw new IllegalArgumentException("License plate must not be blank");
        }
        this.licensePlate = licensePlate.trim().toUpperCase(Locale.ROOT);
        this.type = Objects.requireNonNull(type, "Vehicle type is required");
    }

    public String getLicensePlate() { return licensePlate; }
    public VehicleType getType() { return type; }
}
