package src.com.example.snakesandladders;

/** Immutable identity. A player's position belongs to a particular game. */
public final class Player {
    private final String id;
    private final String name;

    public Player(String id, String name) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Player ID must not be blank");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Player name must not be blank");
        }
        this.id = id.trim();
        this.name = name.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
