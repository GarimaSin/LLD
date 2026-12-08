package src.com.example.parkinglot;

import java.time.Clock;
import java.util.Arrays;

public final class Main {
    private Main() { }

    public static void main(String[] args) {
        ParkingLevel firstLevel = new ParkingLevel(1, Arrays.asList(
                new ParkingSpot("L1-B1", 1, SpotType.BIKE),
                new ParkingSpot("L1-C1", 1, SpotType.COMPACT),
                new ParkingSpot("L1-L1", 1, SpotType.LARGE)));
        ParkingLevel secondLevel = new ParkingLevel(2, Arrays.asList(
                new ParkingSpot("L2-B1", 2, SpotType.BIKE),
                new ParkingSpot("L2-C1", 2, SpotType.COMPACT)));

        ParkingLot lot = new ParkingLot("PARK-1",
                Arrays.asList(firstLevel, secondLevel), Arrays.asList(
                        new Gate("ENTRY-1", GateType.ENTRY, 1),
                        new Gate("ENTRY-2", GateType.ENTRY, 2),
                        new Gate("EXIT-1", GateType.EXIT, 1),
                        new Gate("EXIT-2", GateType.EXIT, 2)));

        InMemoryPaymentGateway gateway = new InMemoryPaymentGateway();
        ParkingLotService service = new ParkingLotService(
                lot, new NearestEntrySpotStrategy(),
                new HourlyPricingStrategy(2000, 5000, 10000),
                gateway, new InMemoryTicketRepository(), Clock.systemUTC());

        ParkingTicket ticket = service.enter(
                new Vehicle("UP-78-AB-1234", VehicleType.CAR), "ENTRY-2");
        System.out.println("Ticket: " + ticket.getId());
        System.out.println("Vehicle: " + ticket.getVehicle().getLicensePlate());
        System.out.println("Level: " + ticket.getLevelNumber() + ", spot: " + ticket.getSpotId());
        System.out.println("Entry time: " + ticket.getEntryTime());

        Receipt receipt = service.exit(ticket.getId(), "EXIT-1");
        long rupees = receipt.getAmountInPaise() / 100;
        long paise = receipt.getAmountInPaise() % 100;
        System.out.printf("Paid: INR %d.%02d, transaction: %s%n",
                rupees, paise, receipt.getTransactionId());
        System.out.println("Spot now available: " + lot.getSpot(ticket.getSpotId()).isAvailable());
        System.out.println("Charges recorded: " + gateway.getUniqueChargeCount());
    }
}
