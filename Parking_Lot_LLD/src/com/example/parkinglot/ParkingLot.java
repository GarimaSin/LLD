package src.com.example.parkinglot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ParkingLot {
    private final String id;
    private final List<ParkingLevel> levels;
    private final List<ParkingSpot> allSpots;
    private final Map<String, ParkingSpot> spotsById;
    private final Map<String, Gate> gatesById;

    public ParkingLot(String id, List<ParkingLevel> levels, List<Gate> gates) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Parking lot ID must not be blank");
        }
        Objects.requireNonNull(levels, "Levels are required");
        Objects.requireNonNull(gates, "Gates are required");
        if (levels.isEmpty()) 
        	throw new IllegalArgumentException("At least one level is required");

        Set<Integer> levelNumbers = new HashSet<Integer>();
        Map<String, ParkingSpot> spots = new HashMap<String, ParkingSpot>();
        List<ParkingSpot> orderedSpots = new ArrayList<ParkingSpot>();
        for (ParkingLevel level : levels) {
            Objects.requireNonNull(level, "Level must not be null");
            if (!levelNumbers.add(level.getNumber())) {
                throw new IllegalArgumentException("Duplicate level: " + level.getNumber());
            }
            for (ParkingSpot spot : level.getSpots()) {
                if (spots.put(spot.getId(), spot) != null) {
                    throw new IllegalArgumentException("Duplicate spot across levels: " + spot.getId());
                }
                orderedSpots.add(spot);
            }
        }

        Map<String, Gate> indexedGates = new HashMap<String, Gate>();
        int entryCount = 0;
        int exitCount = 0;
        for (Gate gate : gates) {
            Objects.requireNonNull(gate, "Gate must not be null");
            if (!levelNumbers.contains(gate.getLevelNumber())) {
                throw new IllegalArgumentException("Gate level does not exist: " + gate.getLevelNumber());
            }
            if (indexedGates.put(gate.getId(), gate) != null) {
                throw new IllegalArgumentException("Duplicate gate ID: " + gate.getId());
            }
            if (gate.getType() == GateType.ENTRY) entryCount++;
            if (gate.getType() == GateType.EXIT) exitCount++;
        }
        if (entryCount == 0 || exitCount == 0) {
            throw new IllegalArgumentException("At least one entry and exit gate required");
        }

        this.id = id.trim();
        this.levels = Collections.unmodifiableList(new ArrayList<ParkingLevel>(levels));
        this.allSpots = Collections.unmodifiableList(orderedSpots);
        this.spotsById = Collections.unmodifiableMap(spots);
        this.gatesById = Collections.unmodifiableMap(indexedGates);
    }

    public String getId() { return id; }
    public List<ParkingLevel> getLevels() { return levels; }
    public List<ParkingSpot> getAllSpots() { return allSpots; }

    public ParkingSpot getSpot(String spotId) {
        ParkingSpot spot = spotsById.get(spotId);
        if (spot == null) throw new IllegalArgumentException("Unknown spot: " + spotId);
        return spot;
    }

    public Gate requireGate(String gateId, GateType expected) {
        Gate gate = gatesById.get(gateId);
        if (gate == null || gate.getType() != expected) {
            throw new IllegalArgumentException("Unknown " + expected + " gate: " + gateId);
        }
        return gate;
    }

    public boolean ownsSpot(ParkingSpot spot) {
        return spot != null && spotsById.get(spot.getId()) == spot;
    }

    public int getAvailableSpotCount() {
        int count = 0;
        for (ParkingSpot spot : allSpots) if (spot.isAvailable()) count++;
        return count;
    }
}
