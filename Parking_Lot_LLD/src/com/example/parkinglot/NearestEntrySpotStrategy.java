package src.com.example.parkinglot;

import java.util.ArrayList;
import java.util.List;

/** Prefer the entry gate's level (then smaller compatible spot types). */
public final class NearestEntrySpotStrategy implements SpotAllocationStrategy {
    @Override
    public List<ParkingSpot> orderCandidates(Vehicle vehicle, Gate entryGate,
                                              List<ParkingSpot> spots) {
        List<ParkingSpot> candidates = new ArrayList<ParkingSpot>();
        for (ParkingSpot spot : spots) {
            if (spot.canFit(vehicle.getType())) candidates.add(spot);
        }
        candidates.sort((a, b) -> {
            int aDistance = Math.abs(a.getLevelNumber() - entryGate.getLevelNumber());
            int bDistance = Math.abs(b.getLevelNumber() - entryGate.getLevelNumber());
            int distance = Integer.compare(aDistance, bDistance);
            if (distance != 0) return distance;
            int size = Integer.compare(a.getType().ordinal(), b.getType().ordinal());
            if (size != 0) return size;
            return a.getId().compareTo(b.getId());
        });
        return candidates;
    }
}
