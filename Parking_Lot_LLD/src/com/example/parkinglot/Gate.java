package src.com.example.parkinglot;

import java.util.Objects;

/** A gate's type identifies whether it accepts entry or exit requests. */
public final class Gate {
    private final String id;
    private final GateType type;
    private final int levelNumber;

    public Gate(String id, GateType type, int levelNumber) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Gate ID must not be blank");
        }
        if (levelNumber < 1) {
            throw new IllegalArgumentException("Gate level must be positive");
        }
        this.id = id.trim();
        this.type = Objects.requireNonNull(type, "Gate type is required");
        this.levelNumber = levelNumber;
    }

    public String getId() { return id; }
    public GateType getType() { return type; }
    public int getLevelNumber() { return levelNumber; }
}
