package src.com.example.parkinglot;

import java.util.ArrayList;
import java.util.List;

/** Try lower levels first, then prefer smaller compatible spot types. 
 * Find all parking spots compatible with the vehicle.
 * Sort those spots by level number, spot size, and spot ID.
 * Return the sorted list so the parking service can try reserving the first available spot.
 * */
public final class FirstAvailableSpotStrategy implements SpotAllocationStrategy {
    @Override
    public List<ParkingSpot> orderCandidates(Vehicle vehicle, Gate entryGate,
                                              List<ParkingSpot> spots) {
        List<ParkingSpot> candidates = new ArrayList<ParkingSpot>();
        
        //Filter compatible parking spots
        for (ParkingSpot spot : spots) {
            if (spot.canFit(vehicle.getType())) 
            	candidates.add(spot);
        }
        
        candidates.sort((a, b) -> {
            int level = Integer.compare(a.getLevelNumber(), b.getLevelNumber());
            if (level != 0) 
            	return level;  // If the result != 0, return level immediately ends this comparison.
            				   // So spot a comes before spot b.
            int size = Integer.compare(a.getType().ordinal(), b.getType().ordinal());
            if (size != 0) 
            	return size;
            
            return a.getId().compareTo(b.getId());
        });
        return candidates;
    }
}
