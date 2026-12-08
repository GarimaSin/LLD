package src.com.example.parkinglot;

import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;

/** Charge for every started hour; minimum one hour. */
public final class HourlyPricingStrategy implements PricingStrategy {
    private final Map<VehicleType, Long> hourlyFees;

    public HourlyPricingStrategy(long bikePaise, long carPaise, long truckPaise) {
        if (bikePaise < 0 || carPaise < 0 || truckPaise < 0) {
            throw new IllegalArgumentException("Hourly fees cannot be negative");
        }
        Map<VehicleType, Long> tmp = new EnumMap<VehicleType, Long>(VehicleType.class);
        tmp.put(VehicleType.BIKE, bikePaise);
        tmp.put(VehicleType.CAR, carPaise);
        tmp.put(VehicleType.TRUCK, truckPaise);
        this.hourlyFees = tmp;
    }

    @Override
    public long calculateFee(ParkingTicket ticket, Instant exitTime) {
        if (exitTime.isBefore(ticket.getEntryTime())) {
            throw new IllegalArgumentException("Exit time cannot precede entry time");
        }
        long seconds = Duration.between(ticket.getEntryTime(), exitTime).getSeconds();
        long hours = seconds / 3600L;
        if (seconds % 3600L != 0) hours++;
        hours = Math.max(1L, hours);
        return Math.multiplyExact(hourlyFees.get(ticket.getVehicle().getType()), hours);
    }
}
