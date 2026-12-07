package src.com.example.snakesandladders;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Immutable board configuration. Multiple players may occupy the same cell. */
public final class Board {
    private final int size;
    private final Map<Integer, Jump> jumps;

    public Board(int size, List<Jump> jumps) {
        if (size < 2) {
            throw new IllegalArgumentException("Board must have at least two cells");
        }
        Objects.requireNonNull(jumps, "Jumps are required");
        Map<Integer, Jump> byStart = new HashMap<>();
        for (Jump jump : jumps) {
            Objects.requireNonNull(jump, "Jump must not be null");
            if (jump.getStart() >= size || jump.getEnd() > size) {
                throw new IllegalArgumentException(
                        "Jump must stay within the board and cannot start on the final cell");
            }
            if (byStart.putIfAbsent(jump.getStart(), jump) != null) {
                throw new IllegalArgumentException(
                        "Multiple jumps cannot start at cell " + jump.getStart());
            }
        }
        this.size = size;
        this.jumps = Collections.unmodifiableMap(new HashMap<>(byStart));
    }

    public int getSize() {
        return size;
    }

    /** Exactly one lookup: jump destinations are not followed again this turn. */
    public Optional<Jump> getJumpAt(int position) {
        if (position < 1 || position > size) {
            throw new IllegalArgumentException("Position must be within the board");
        }
        return Optional.ofNullable(jumps.get(position));
    }
}
