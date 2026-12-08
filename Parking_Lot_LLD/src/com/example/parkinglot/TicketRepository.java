package src.com.example.parkinglot;

public interface TicketRepository {
    void save(ParkingTicket ticket);
    ParkingTicket findById(String ticketId);
}
