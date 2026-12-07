package src.com.example.snakesandladders;

/** A die with a fixed number of sides; roll() returns a value in 1..getSides(). */
public interface Dice {
    int roll();

    int getSides();
}
