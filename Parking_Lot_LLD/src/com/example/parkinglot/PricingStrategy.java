package src.com.example.parkinglot;

import java.time.Instant;

/** All amounts are in paise (integer minor currency units). */
public interface PricingStrategy {
    long calculateFee(ParkingTicket ticket, Instant exitTime);
}
