package src.com.example.snakesandladders;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/** Console UI; all rules remain in the game engine. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        String[] names = args.length == 0 ? new String[]{"Alice", "Bob"} : args;
        if (names.length < 2) {
            System.out.println("Please supply at least two names, or no names for Alice and Bob.");
            return;
        }
        List<Player> players = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            if (names[i] == null || names[i].trim().isEmpty()) {
                System.out.println("Player names must not be blank.");
                return;
            }
            players.add(new Player("P" + (i + 1), names[i]));
        }

        Board board = new Board(100, Arrays.asList(
                new Jump(2, 38), new Jump(7, 14), new Jump(8, 31),
                new Jump(15, 26), new Jump(21, 42), new Jump(28, 84),
                new Jump(36, 44), new Jump(51, 67), new Jump(71, 91),
                new Jump(78, 98),
                new Jump(16, 6), new Jump(46, 25), new Jump(49, 11),
                new Jump(62, 19), new Jump(64, 60), new Jump(74, 53),
                new Jump(89, 68), new Jump(92, 88), new Jump(95, 75),
                new Jump(99, 80)
        ));
        SnakeAndLaddersGame game = new SnakeAndLaddersGame(board, new StandardDice(6), players);

        System.out.println("Snake and Ladders: reach cell 100 exactly. No extra turn on six.");
        try (Scanner scanner = new Scanner(System.in)) {
            while (game.getStatus() == GameStatus.IN_PROGRESS) {
                Player current = game.getCurrentPlayer();
                System.out.printf("%s is at %d. Press Enter to roll, or q to quit: ",
                        current.getName(), game.getPosition(current.getId()));
                if (!scanner.hasNextLine()) {
                    return;
                }
                String input = scanner.nextLine().trim();
                if (input.equalsIgnoreCase("q")) {
                    return;
                }
                if (!input.isEmpty()) {
                    System.out.println("Use Enter to roll, or q to quit.");
                    continue;
                }
                printMove(game.playTurn(current.getId()));
            }
        }
        Optional<Player> winner = game.getWinner();
        if (winner.isPresent()) {
            System.out.println("Winner: " + winner.get().getName());
        }
    }

    private static void printMove(Move move) {
        if (move.isOvershoot()) {
            System.out.printf("%s rolled %d and stays at %d: the roll exceeds the final cell.%n",
                    move.getPlayer().getName(), move.getDiceValue(), move.getToPosition());
            return;
        }
        System.out.printf("%s rolled %d: %d -> %d",
                move.getPlayer().getName(), move.getDiceValue(),
                move.getFromPosition(), move.getToPosition());
       
        Optional<Jump> appliedJump = move.getJump();
        if (appliedJump.isPresent()) {
            Jump jump = appliedJump.get();
            System.out.printf(" (%s %d -> %d)", jump.getType(), jump.getStart(), jump.getEnd());
        }
        System.out.println();
    }
}
