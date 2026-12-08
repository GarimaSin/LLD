package src.com.example.parkinglot;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryTicketRepository implements TicketRepository {
    private final ConcurrentHashMap<String, ParkingTicket> tickets =
            new ConcurrentHashMap<String, ParkingTicket>();

    @Override
    public void save(ParkingTicket ticket) {
        Objects.requireNonNull(ticket, "Ticket is required");
        if (tickets.putIfAbsent(ticket.getId(), ticket) != null) {
            throw new IllegalStateException("Ticket ID already exists: " + ticket.getId());
        }
    }

    @Override
    public ParkingTicket findById(String ticketId) {
        ParkingTicket ticket = tickets.get(ticketId);
        if (ticket == null) throw new IllegalArgumentException("Unknown ticket: " + ticketId);
        return ticket;
    }
}
