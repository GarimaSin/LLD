package src.com.example.parkinglot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class RandomSpotStrategy implements SpotAllocationStrategy {
    @Override
    public List<ParkingSpot> orderCandidates(Vehicle vehicle, Gate entryGate,
                                              List<ParkingSpot> spots) {
        List<ParkingSpot> candidates = new ArrayList<ParkingSpot>();
        for (ParkingSpot spot : spots) {
            if (spot.canFit(vehicle.getType())) candidates.add(spot);
        }
        Collections.shuffle(candidates);
        return candidates;
    }
}
