# Parking Lot System — Java 8 Low-Level Design

A runnable Java 8 low-level design implementing multiple gates and levels, vehicle-type-based spot selection, fixed/hourly pricing, ticket creation, payment, concurrent entry and idempotent exit.

## Files

- `class_diagram.mmd`: full UML class diagram (Mermaid).
- `src/com/example/parkinglot/`: 25 Java 8 production files.
- `test/com/example/parkinglot/ParkingLotTests.java`: 22 plain-Java tests (no external libraries).

## Requirements and assumptions

- Multiple entry and exit gates, associated with parking levels.
- Vehicle types: `BIKE`, `CAR`, `TRUCK`.
- Spot types: `BIKE`, `COMPACT`, `LARGE`. Bikes fit any spot; cars fit compact/large; trucks fit large.
- Allocation policies: `FirstAvailableSpotStrategy`, `NearestEntrySpotStrategy`, `RandomSpotStrategy`.
- Pricing: `FixedPricingStrategy` and `HourlyPricingStrategy`, with per-vehicle rates in paise. Hourly pricing bills every started hour, minimum one hour.
- One active ticket per normalized license plate.
- Ticket stores vehicle, entry gate, level, spot, and entry time.
- Exit calculates the charge, confirms payment, closes the ticket, and frees the spot.
- The payment gateway must support idempotency using ticket ID as the key.
- This is an in-memory **single-JVM** sample, not a distributed production service.

## Compile and run

On JDK 8:

```bash
mkdir -p out
javac -d out src/com/example/parkinglot/*.java test/com/example/parkinglot/*.java
java -cp out com.example.parkinglot.Main
java -cp out com.example.parkinglot.ParkingLotTests
```

On a newer JDK, compile for Java 8 compatibility:

```bash
mkdir -p out
javac --release 8 -d out src/com/example/parkinglot/*.java test/com/example/parkinglot/*.java
java -cp out com.example.parkinglot.Main
java -cp out com.example.parkinglot.ParkingLotTests
```

## Core entry flow

1. Validate the vehicle and selected entry gate.
2. Ask the injected allocation strategy to order compatible candidate spots.
3. Try to reserve each spot using `AtomicReference.compareAndSet(null, ticketId)`; another gate cannot reserve the same spot simultaneously.
4. Atomically register the active license plate (one ticket per vehicle).
5. Save a ticket with vehicle, entry gate, level, spot, and entry time.
6. On a failure before issuing the ticket, undo the plate registration and release only the spot reserved by that ticket.

## Core exit flow

1. Validate exit gate and find the ticket.
2. Synchronize on the specific ticket, not the entire parking lot.
3. If already closed, return the same receipt without charging again.
4. Calculate the fee using the injected pricing strategy.
5. Charge with the ticket ID as a payment idempotency key.
6. On confirmed payment, release the spot with `compareAndSet(ticketId, null)`.
7. Close the ticket, save its receipt, and remove the plate from the active index.

## Concurrency

- Reserving a spot is a CAS operation on **that spot**, not a global lock.
- Ticket exit processing uses a lock on **that ticket**, allowing other tickets to exit concurrently.
- In-memory repositories and the active plate index use `ConcurrentHashMap`.
- Ownership-checked spot release prevents an old ticket from releasing a spot currently held by a new ticket.
- A failed payment leaves the ticket active and its spot occupied.

## Production considerations

The sample is designed for one application process. For multiple JVMs or restarts:

- Move spot occupancy and ticket/plate uniqueness to a transactional database. Use conditional updates (`WHERE occupied_by IS NULL`) or row locking, plus a unique constraint on active license plates.
- Persist payment attempts and ticket state transitions. Use the payment provider's idempotency key to avoid duplicate charges.
- Persist `PAYMENT_PENDING`, `PAID`, and `CLOSED` states so a crash between charging and releasing a spot can be recovered by reconciliation.
- Add indexes or per-type available-spot pools for high capacity, instead of sorting/scanning all spots on each entry.
- Persist receipt and audit events, and integrate with physical gate controllers.

## Main classes

- `ParkingLot`, `ParkingLevel`, `ParkingSpot`, `Vehicle`, `Gate`: domain model.
- `ParkingTicket`, `Receipt`, `TicketRepository`: parking sessions and persistence abstraction.
- `ParkingLotService`: entry and exit coordinator.
- `SpotAllocationStrategy`: strategy pattern for spot choice.
- `PricingStrategy`: strategy pattern for fees.
- `PaymentGateway`: replaceable payment system boundary.

## Tests

22 test groups cover compatibility, allocation strategies, ticket fields, fixed/hourly pricing, payment, invalid gate and time, duplicate plate, rollback on save failure, concurrent requests for one spot, concurrent requests for one license plate, concurrent exits, and independent spots.
