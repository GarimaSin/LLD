package src.com.example.snakesandladders;

import java.util.Objects;
import java.util.Optional;

/** Immutable result of one turn, including turns skipped due to an overshoot. */
public final class Move {
    private final Player player;
    private final int fromPosition;
    private final int diceValue;
    private final int toPosition;
    private final Jump jump;
    private final boolean overshoot;

    // Only the game package creates moves; the game validates the transition.
    Move(Player player, int fromPosition, int diceValue,
         int toPosition, Jump jump, boolean overshoot) {
        this.player = Objects.requireNonNull(player, "Player is required");
        this.fromPosition = fromPosition;
        this.diceValue = diceValue;
        this.toPosition = toPosition;
        this.jump = jump;
        this.overshoot = overshoot;
    }

    public Player getPlayer() {
        return player;
    }

    public int getFromPosition() {
        return fromPosition;
    }

    public int getDiceValue() {
        return diceValue;
    }

    public int getToPosition() {
        return toPosition;
    }

    public Optional<Jump> getJump() {
        return Optional.ofNullable(jump);
    }

    public boolean isOvershoot() {
        return overshoot;
    }
}
