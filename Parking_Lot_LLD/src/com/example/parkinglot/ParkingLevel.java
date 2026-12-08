package src.com.example.parkinglot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class ParkingLevel {
    private final int number;
    private final List<ParkingSpot> spots;

    public ParkingLevel(int number, List<ParkingSpot> spots) {
        if (number < 1) 
        	throw new IllegalArgumentException("Level must be positive");
        
        Objects.requireNonNull(spots, "Spots are required");
        Set<String> ids = new HashSet<String>();
        for (ParkingSpot spot : spots) {
            Objects.requireNonNull(spot, "Spot must not be null");
            if (spot.getLevelNumber() != number) {
                throw new IllegalArgumentException("Spot belongs to a different level");
            }
            if (!ids.add(spot.getId())) {
                throw new IllegalArgumentException("Duplicate spot ID: " + spot.getId());
            }
        }
        this.number = number;
        this.spots = Collections.unmodifiableList(new ArrayList<ParkingSpot>(spots));
    }

    public int getNumber() { return number; }
    public List<ParkingSpot> getSpots() { return spots; }
}
