package src.com.example.snakesandladders;

/** One directed transition: snake head to tail, or ladder bottom to top. */
public final class Jump {
    private final int start;
    private final int end;

    public Jump(int start, int end) {
        if (start < 1 || end < 1) {
            throw new IllegalArgumentException("Jump endpoints must be positive");
        }
        if (start == end) {
            throw new IllegalArgumentException("A jump must change position");
        }
        this.start = start;
        this.end = end;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    public JumpType getType() {
        // Deriving the type prevents an upward jump being labelled a snake.
        return end > start ? JumpType.LADDER : JumpType.SNAKE;
    }
}
