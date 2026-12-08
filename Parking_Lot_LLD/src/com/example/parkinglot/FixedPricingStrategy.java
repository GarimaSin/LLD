package src.com.example.parkinglot;

import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** A one-time price per vehicle type, regardless of stay duration. */
public final class FixedPricingStrategy implements PricingStrategy {
    private final Map<VehicleType, Long> fees;

    public FixedPricingStrategy(long bikePaise, long carPaise, long truckPaise) {
        if (bikePaise < 0 || carPaise < 0 || truckPaise < 0) {
            throw new IllegalArgumentException("Fees cannot be negative");
        }
        Map<VehicleType, Long> tmp = new EnumMap<VehicleType, Long>(VehicleType.class);
        tmp.put(VehicleType.BIKE, bikePaise);
        tmp.put(VehicleType.CAR, carPaise);
        tmp.put(VehicleType.TRUCK, truckPaise);
        this.fees = tmp;
    }

    @Override
    public long calculateFee(ParkingTicket ticket, Instant exitTime) {
        if (exitTime.isBefore(ticket.getEntryTime())) {
            throw new IllegalArgumentException("Exit time cannot precede entry time");
        }
        return fees.get(ticket.getVehicle().getType());
    }
}
