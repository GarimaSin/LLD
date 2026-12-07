# Snake and Ladders — Java 8 Low-Level Design

This project contains a small, runnable Java 8 console game, its class diagram, and deterministic tests. It uses only the Java standard library.

## Java 8 compatibility

The game rules, public API, and class diagram are the same as in the original design. The implementation uses Java 8-compatible APIs throughout, including the tests.

| Newer API used previously | Java 8 replacement |
| --- | --- |
| `List.of(...)` | `Arrays.asList(...)` for configuration, followed by defensive copies where stored |
| `List.copyOf(...)` | `Collections.unmodifiableList(new ArrayList<>(...))` |
| `Map.copyOf(...)` | `Collections.unmodifiableMap(new HashMap<>(...))` |
| `String.strip()` / `String.isBlank()` | `trim()` / `trim().isEmpty()` |
| `Optional.isEmpty()` | `!optional.isPresent()` |
| No-argument `Optional.orElseThrow()` | `get()` when presence is established or required by a test assertion |

Collection snapshots remain independent of later game updates because the wrapper encloses a copy. Java 8 `trim()` is used for names, IDs, and console input; its whitespace rules differ from Unicode-aware `strip()`.

## Rules

- Two or more players; the order supplied to the constructor is the turn order.
- The default board contains cells 1 through 100. Everyone starts at 0, outside the board.
- A player rolls one six-sided die once per turn. Neither entering the board nor receiving another turn depends on rolling a six.
- Landing on a ladder's bottom moves the player to its top. Landing on a snake's head moves the player to its tail.
- Apply at most one jump per turn. A jump destination does not trigger another jump.
- An overshoot leaves the player in place and consumes the turn. It does not trigger a jump from that unchanged position.
- The first player whose final position is the last cell wins. This includes arriving there by ladder.
- Several players may share a cell. Further turns are rejected once the game is won.

The board size and die size are configurable in code. The other rules above are fixed in this version. The engine assumes one caller at a time; it is not a concurrent network service.

## Responsibilities

| Class | Responsibility |
| --- | --- |
| `Player` | Immutable ID and name. It does not store a position. |
| `Board` | Immutable board size and a map from jump start cells to jumps. |
| `Jump` | Immutable start and end; derives whether the transition is a snake or a ladder. |
| `Dice` | Defines a die with a fixed number of sides and a roll in the range 1..getSides(). |
| `StandardDice` | Uses Java's random-number generator to implement a standard die. |
| `SnakeAndLaddersGame` | Owns positions, turn order, history, status, and winner; processes a turn. |
| `Move` | Immutable result containing the player, start, roll, final position, optional jump, and overshoot flag. |
| `GameStatus` | Distinguishes an active game from a won game. |
| `JumpType` | Names an upward transition LADDER and a downward transition SNAKE. |
| `Main` | Creates the game and handles console input/output. |

## Class diagram

Constructors and private helpers are omitted. `+` means public and `-` means private. A filled diamond denotes ownership of the game's move history; ordinary arrows denote references. The board and player objects can be reused because they are immutable.

```mermaid
classDiagram
    direction TB

    class SnakeAndLaddersGame {
        -Board board
        -Dice dice
        -List~Player~ players
        -Map positions
        -List~Move~ moveHistory
        -int currentPlayerIndex
        -GameStatus status
        -Player winner
        +playTurn(String playerId) Move
        +getCurrentPlayer() Player
        +getPosition(String playerId) int
        +getPositions() Map
        +getPlayers() List~Player~
        +getMoveHistory() List~Move~
        +getStatus() GameStatus
        +getWinner() Optional~Player~
    }

    class Board {
        -int size
        -Map jumps
        +getSize() int
        +getJumpAt(int position) Optional~Jump~
    }

    class Player {
        -String id
        -String name
        +getId() String
        +getName() String
    }

    class Jump {
        -int start
        -int end
        +getStart() int
        +getEnd() int
        +getType() JumpType
    }

    class Dice {
        <<interface>>
        +roll() int
        +getSides() int
    }

    class StandardDice {
        -int sides
        +roll() int
        +getSides() int
    }

    class Move {
        -Player player
        -int fromPosition
        -int diceValue
        -int toPosition
        -Jump jump
        -boolean overshoot
        +getPlayer() Player
        +getFromPosition() int
        +getDiceValue() int
        +getToPosition() int
        +getJump() Optional~Jump~
        +isOvershoot() boolean
    }

    class GameStatus {
        <<enumeration>>
        IN_PROGRESS
        WON
    }

    class JumpType {
        <<enumeration>>
        SNAKE
        LADDER
    }

    class Main {
        +main(String[] args) void$
    }

    Main ..> SnakeAndLaddersGame : creates and runs
    SnakeAndLaddersGame --> "1" Board : board
    SnakeAndLaddersGame --> "1" Dice : dice
    SnakeAndLaddersGame --> "2..*" Player : participants
    SnakeAndLaddersGame --> "0..1" Player : winner
    SnakeAndLaddersGame "1" *-- "0..*" Move : moveHistory
    SnakeAndLaddersGame --> GameStatus : status
    Dice <|.. StandardDice
    Board --> "0..*" Jump : indexed by start
    Move --> "1" Player : player
    Move --> "0..1" Jump : applied jump
    Jump ..> JumpType : derives type
```

The map field types are `Map<String, Integer>` for game positions and `Map<Integer, Jump>` for board jumps. They are shortened to `Map` in the diagram for readability.

## Design decisions

### Positions belong to the game

A player has an identity that can be reused across games. Its position is specific to one game, so the game stores `playerId -> position`. Sharing the same immutable Player between two games cannot mix up their positions. The board has no occupancy state because multiple players may occupy a cell.

### One Jump class

A snake and a ladder both map a starting cell to an ending cell. Their only difference here is the direction. `getType()` derives the type from that direction, avoiding contradictory stored data. Separate subclasses would add little for the current rules.

### A map is enough for the board

Numbered movement is one-dimensional even when the board is drawn as a grid. Cells without a snake or ladder have no extra data, so they do not need individual objects or entries in an array. A map allows a direct lookup of the optional transition at the landing cell.

### Dice is injected

The game depends on the Dice interface. Main supplies StandardDice, while the tests supply a fixed sequence of rolls. The same game code handles both implementations. A test die still obeys the configured die's value range unless a test intentionally checks invalid-output handling.

### Single jump per turn

Only the original landing cell is checked. If jumps are 2 -> 9 and 9 -> 4, a roll landing on 2 ends the turn at 9. This is a chosen rule, so recursive jump resolution and cycle detection are unnecessary. Supporting chained jumps would require an explicit rule change and cycle handling.

## Turn processing

1. Reject a game that has already been won.
2. Normalize and validate the supplied ID, and verify it is that player's turn.
3. Roll the die and validate its output.
4. Check `diceValue > boardSize - currentPosition`. This detects an overshoot without adding integers that might overflow.
5. On a valid move, compute the landing cell and apply its optional jump once.
6. Store the final position and append an immutable Move, including an overshoot when one occurs.
7. If the final position is the last cell, set the winner and status to WON.
8. Otherwise, advance the player index, including after an overshoot or a six.

The caller is checked before rolling, so a rejected turn does not consume a roll. The winner check happens after applying a jump, so a ladder may end the game.

## Example using Main's board

| Turn | Player | From | Roll | Landing | Jump | Final |
| --- | --- | ---: | ---: | ---: | --- | ---: |
| 1 | Alice | 0 | 2 | 2 | Ladder 2 -> 38 | 38 |
| 2 | Bob | 0 | 6 | 6 | None | 6 |
| 3 | Alice | 38 | 4 | 42 | None | 42 |
| 4 | Bob | 6 | 2 | 8 | Ladder 8 -> 31 | 31 |
| 5 | Alice | 42 | 4 | 46 | Snake 46 -> 25 | 25 |

These are illustrative rolls; the interactive game uses a random die. Separately, a player at 98 stays at 98 after rolling 4, because 102 exceeds 100. Rolling 2 from 98 wins.

## Validation and state protection

- Player IDs and names must be nonblank; both are trimmed. IDs must be unique within a game after trimming and are case-sensitive.
- A game needs at least two non-null players, a board, and a die.
- A die must have at least two sides, and each roll must stay within its advertised range.
- Board size must be at least two. Jump endpoints must be positive, within the board, and different.
- No two jumps may start at the same cell. A jump cannot start on the final cell. A ladder may end there.
- Unknown players, wrong turns, and turns after completion fail explicitly.
- Player order and board configuration are copied during construction.
- Position and history getters return unmodifiable snapshots. Player, Jump, and Move objects are immutable.
- Invalid arguments/configuration use IllegalArgumentException (or NullPointerException for required null references). Wrong game state and invalid die output use IllegalStateException.

## Complexity

Let P be the number of players, J the number of snakes and ladders, and T the number of turns recorded.

| Operation | Complexity |
| --- | --- |
| Construct board and game | O(J + P), expected |
| Play one turn | O(1), expected and amortized |
| Read one player's position | O(1), expected |
| Copy the current positions | O(P) |
| Copy the move history | O(T) |
| Stored state including history | O(P + J + T) |

Per-turn cost includes expected map lookups and amortized ArrayList append. Total turns are not bounded by the board size: snakes and overshoots can prolong the game. History retention can be bounded if a long-running application requires it.

## Compile and run

From this project's root, using JDK 8:

```bash
javac -d out src/com/example/snakesandladders/*.java
java -cp out com.example.snakesandladders.Main
```

Press Enter for the current player to roll, or enter q to quit. Optional command-line arguments set player names:

```bash
java -cp out com.example.snakesandladders.Main Alice Bob Charlie
```

## Run the tests

```bash
javac -d out src/com/example/snakesandladders/*.java test/com/example/snakesandladders/*.java
java -cp out com.example.snakesandladders.SnakeAndLaddersGameTest
```

The dependency-free test runner uses deterministic dice. It checks game behaviour, validation, and protection of game state rather than statistical dice fairness.

When compiling with a newer JDK, use `--release 8` to check Java 8 language/API compatibility and produce Java 8 bytecode:

```bash
javac --release 8 -d out src/com/example/snakesandladders/*.java test/com/example/snakesandladders/*.java
java -cp out com.example.snakesandladders.SnakeAndLaddersGameTest
```

The `--release` option belongs to newer JDKs; use the earlier commands when running the JDK 8 compiler itself.

## Extensions

An extra turn on six changes the turn-advance rule. A different finish rule changes overshoot handling. Add dedicated policy interfaces when several such variants need to coexist. A web or multiplayer version would need persistence, authorization of player actions, and serialized turn processing per game; these concerns are outside this in-memory console design.

Project contents: Java source files under src, a Java test runner under test, and the standalone Mermaid source under docs/class_diagram.mmd.

