package src.com.example.parkinglot;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe in one JVM. Different spots and tickets do not share a global lock. */
public final class ParkingLotService {
    private final ParkingLot lot;
    private final SpotAllocationStrategy allocationStrategy;
    private final PricingStrategy pricingStrategy;
    private final PaymentGateway paymentGateway;
    private final TicketRepository ticketRepository;
    private final Clock clock;

    // Prevent one plate from occupying multiple spots simultaneously.
    private final ConcurrentHashMap<String, String> activeTicketByPlate =
            new ConcurrentHashMap<String, String>();

    public ParkingLotService(ParkingLot lot,
                             SpotAllocationStrategy allocationStrategy,
                             PricingStrategy pricingStrategy,
                             PaymentGateway paymentGateway,
                             TicketRepository ticketRepository,
                             Clock clock) {
        this.lot = Objects.requireNonNull(lot, "Parking lot required");
        this.allocationStrategy = Objects.requireNonNull(allocationStrategy, "Allocation strategy required");
        this.pricingStrategy = Objects.requireNonNull(pricingStrategy, "Pricing strategy required");
        this.paymentGateway = Objects.requireNonNull(paymentGateway, "Payment gateway required");
        this.ticketRepository = Objects.requireNonNull(ticketRepository, "Ticket repository required");
        this.clock = Objects.requireNonNull(clock, "Clock required");
    }

    /** Allocate one compatible spot, then issue a ticket. */
    public ParkingTicket enter(Vehicle vehicle, String entryGateId) {
        Objects.requireNonNull(vehicle, "Vehicle required");
        Gate gate = lot.requireGate(entryGateId, GateType.ENTRY);
        String ticketId = UUID.randomUUID().toString();

        List<ParkingSpot> candidates = allocationStrategy.orderCandidates(
                vehicle, gate, lot.getAllSpots());
        Objects.requireNonNull(candidates, "Strategy returned null candidates");

        ParkingSpot reservedSpot = null;
        for (ParkingSpot candidate : candidates) {
            if (candidate == null || !candidate.canFit(vehicle.getType())) continue;
            // A custom strategy must not be allowed to reserve a foreign spot.
            if (!lot.ownsSpot(candidate)) continue;
            if (candidate.tryReserve(ticketId)) {
                reservedSpot = candidate;
                break;
            }
        }
        if (reservedSpot == null) {
            throw new IllegalStateException("No compatible parking spot is available");
        }

        boolean plateRegistered = false;
        try {
            String existingTicketId = activeTicketByPlate.putIfAbsent(
                    vehicle.getLicensePlate(), ticketId);
            if (existingTicketId != null) {
                throw new IllegalStateException("Vehicle is already parked");
            }
            plateRegistered = true;

            Instant entryTime = clock.instant();
            ParkingTicket ticket = new ParkingTicket(
                    ticketId, vehicle, reservedSpot, gate.getId(), entryTime);
            ticketRepository.save(ticket);
            return ticket;
        } catch (RuntimeException ex) {
            if (plateRegistered) {
                activeTicketByPlate.remove(vehicle.getLicensePlate(), ticketId);
            }
            reservedSpot.release(ticketId);
            throw ex;
        }
    }

    /** Idempotent exit: close only after confirmed payment, then free the spot. */
    public Receipt exit(String ticketId, String exitGateId) {
        lot.requireGate(exitGateId, GateType.EXIT);
        ParkingTicket ticket = ticketRepository.findById(ticketId);

        // Lock only this ticket. Other vehicles can enter/exit concurrently.
        synchronized (ticket) {
            if (ticket.getStatus() == TicketStatus.CLOSED) {
                return ticket.getReceipt().get();
            }

            Instant exitTime = clock.instant();
            long fee = pricingStrategy.calculateFee(ticket, exitTime);
            if (fee < 0) throw new IllegalStateException("Pricing cannot return a negative fee");

            // The ticket ID is the stable idempotency key for payment retries.
            PaymentResult payment = paymentGateway.charge(ticket.getId(), fee);
            if (payment.getAmountInPaise() != fee) {
                throw new IllegalStateException("Gateway confirmed a different amount");
            }

            ParkingSpot spot = lot.getSpot(ticket.getSpotId());
            if (!spot.release(ticket.getId())) {
                // In a persistent system, reconciliation handles paid-but-not-closed tickets.
                throw new IllegalStateException("Spot is not owned by this ticket");
            }

            Receipt receipt = new Receipt(
                    UUID.randomUUID().toString(), ticket.getId(), exitGateId,
                    exitTime, fee, payment.getTransactionId());
            ticket.close(receipt);
            activeTicketByPlate.remove(ticket.getVehicle().getLicensePlate(), ticket.getId());
            return receipt;
        }
    }
}
