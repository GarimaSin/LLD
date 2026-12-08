package src.com.example.parkinglot;

import java.util.List;

/** Returns candidates in preferred order; the service reserves them atomically. */
public interface SpotAllocationStrategy {
    List<ParkingSpot> orderCandidates(Vehicle vehicle, Gate entryGate, List<ParkingSpot> spots);
}
