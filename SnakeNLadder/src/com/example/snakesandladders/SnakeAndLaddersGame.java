package src.com.example.snakesandladders;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Single-threaded game engine. The caller serializes access to a game.
 * Board and player identities are immutable; all changing game state lives here.
 */
public final class SnakeAndLaddersGame {
    private final Board board;
    private final Dice dice;
    private final List<Player> players;
    private final Map<String, Integer> positions;
    private final List<Move> moveHistory = new ArrayList<>();
    private int currentPlayerIndex;
    private GameStatus status = GameStatus.IN_PROGRESS;
    private Player winner;

    public SnakeAndLaddersGame(Board board, Dice dice, List<Player> players) {
        this.board = Objects.requireNonNull(board, "Board is required");
        this.dice = Objects.requireNonNull(dice, "Dice is required");
        
        Objects.requireNonNull(players, "Players are required");
        if (players.size() < 2) {
            throw new IllegalArgumentException("At least two players are required");
        }
        if (dice.getSides() < 2) {
            throw new IllegalArgumentException("A dice must have at least two sides");
        }
        
        Map<String, Integer> initialPositions = new HashMap<>();
        for (Player player : players) {
            Objects.requireNonNull(player, "Player must not be null");
            if (initialPositions.putIfAbsent(player.getId(), 0) != null) {
                throw new IllegalArgumentException("Player IDs must be unique");
            }
        }
        this.players = Collections.unmodifiableList(new ArrayList<>(players));
        this.positions = initialPositions;
    }

    public Move playTurn(String playerId) {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("The game has already finished");
        }
        String id = requirePlayerId(playerId);
        Player player = players.get(currentPlayerIndex);
        if (!player.getId().equals(id)) {
            throw new IllegalStateException("It is " + player.getName() + "'s turn");
        }

        // Check the caller before rolling, so an invalid turn consumes no roll.
        int diceValue = dice.roll();
        if (diceValue < 1 || diceValue > dice.getSides()) {
            throw new IllegalStateException("Dice returned an invalid value");
        }
        int fromPosition = positions.get(id);

        // This comparison avoids overflow when the board size is configurable.
        boolean overshoot = diceValue > board.getSize() - fromPosition;
        int toPosition = fromPosition;
        Jump jump = null;
        if (!overshoot) {
            int landingPosition = fromPosition + diceValue;
            jump = board.getJumpAt(landingPosition).orElse(null);
            toPosition = jump == null ? landingPosition : jump.getEnd();
        }

        Move move = new Move(player, fromPosition, diceValue,
                toPosition, jump, overshoot);
        positions.put(id, toPosition);
        moveHistory.add(move);

        // A ladder ending on the final cell wins too.
        if (toPosition == board.getSize()) {
            status = GameStatus.WON;
            winner = player;
        } else {
            // Overshoots and rolls of six both consume exactly one turn.
            currentPlayerIndex = (currentPlayerIndex + 1) % players.size();
        }
        return move;
    }

    public Player getCurrentPlayer() {
        if (status != GameStatus.IN_PROGRESS) {
            throw new IllegalStateException("There is no next turn after the game finishes");
        }
        return players.get(currentPlayerIndex);
    }

    public List<Player> getPlayers() {
        return players;
    }

    public int getPosition(String playerId) {
        return positions.get(requirePlayerId(playerId));
    }

    public Map<String, Integer> getPositions() {
        return Collections.unmodifiableMap(new HashMap<>(positions));
    }

    public List<Move> getMoveHistory() {
        return Collections.unmodifiableList(new ArrayList<>(moveHistory));
    }

    public GameStatus getStatus() {
        return status;
    }

    public Optional<Player> getWinner() {
        return Optional.ofNullable(winner);
    }

    private String requirePlayerId(String playerId) {
        if (playerId == null || playerId.trim().isEmpty()) {
            throw new IllegalArgumentException("Player ID must not be blank");
        }
        String id = playerId.trim();
        if (!positions.containsKey(id)) {
            throw new IllegalArgumentException("Unknown player: " + id);
        }
        return id;
    }
}
