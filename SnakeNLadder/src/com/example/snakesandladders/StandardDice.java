package src.com.example.snakesandladders;

import java.util.concurrent.ThreadLocalRandom;

public final class StandardDice implements Dice {
    private final int sides;

    public StandardDice(int sides) {
        if (sides < 2) {
            throw new IllegalArgumentException("A die must have at least two sides");
        }
        this.sides = sides;
    }

    @Override
    public int roll() {
        return ThreadLocalRandom.current().nextInt(sides) + 1;
    }

    @Override
    public int getSides() {
        return sides;
    }
}
