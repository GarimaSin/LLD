package test.com.example.parkinglot;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import src.com.example.parkinglot.FirstAvailableSpotStrategy;
import src.com.example.parkinglot.FixedPricingStrategy;
import src.com.example.parkinglot.Gate;
import src.com.example.parkinglot.GateType;
import src.com.example.parkinglot.HourlyPricingStrategy;
import src.com.example.parkinglot.InMemoryPaymentGateway;
import src.com.example.parkinglot.InMemoryTicketRepository;
import src.com.example.parkinglot.NearestEntrySpotStrategy;
import src.com.example.parkinglot.ParkingLevel;
import src.com.example.parkinglot.ParkingLot;
import src.com.example.parkinglot.ParkingLotService;
import src.com.example.parkinglot.ParkingSpot;
import src.com.example.parkinglot.ParkingTicket;
import src.com.example.parkinglot.PaymentGateway;
import src.com.example.parkinglot.PaymentResult;
import src.com.example.parkinglot.PricingStrategy;
import src.com.example.parkinglot.RandomSpotStrategy;
import src.com.example.parkinglot.Receipt;
import src.com.example.parkinglot.SpotAllocationStrategy;
import src.com.example.parkinglot.SpotType;
import src.com.example.parkinglot.TicketRepository;
import src.com.example.parkinglot.TicketStatus;
import src.com.example.parkinglot.Vehicle;
import src.com.example.parkinglot.VehicleType;

public final class ParkingLotTests {
    private static int passed;

    public static void main(String[] args) throws Exception {
        run("spot compatibility", new Case() { public void run() { spotCompatibility(); }});
        run("select closest gate level", new Case() { public void run() { nearestGate(); }});
        run("first available prefers smaller spots", new Case() { public void run() { firstAvailable(); }});
        run("random candidate selection", new Case() { public void run() { randomCandidates(); }});
        run("ticket contains required details", new Case() { public void run() { ticketContents(); }});
        run("fixed pricing", new Case() { public void run() { fixedPrice(); }});
        run("started-hour billing", new Case() { public void run() { hourlyPrice(); }});
        run("hourly billing at zero duration", new Case() { public void run() { minimumHour(); }});
        run("invalid times rejected", new Case() { public void run() { invalidTime(); }});
        run("exit releases spot", new Case() { public void run() { releasesSpot(); }});
        run("duplicate exit idempotency", new Case() { public void run() { duplicateExit(); }});
        run("double entry of same license rejected", new Case() { public void run() { duplicateVehicle(); }});
        run("same license can park after exit", new Case() { public void run() { sameVehicleReturns(); }});
        run("full board rejects entry", new Case() { public void run() { fullLot(); }});
        run("invalid gate request rejected", new Case() { public void run() { wrongGate(); }});
        run("failed payment preserves spot", new Case() { public void run() { failedPayment(); }});
        run("failed ticket save rolls back reservation", new Case() { public void run() { saveFailureRollsBack(); }});
        run("parallel entry on one spot", new Case() { public void run() throws Exception { concurrentEntry(); }});
        run("parallel same-plate entry on two spots", new Case() { public void run() throws Exception { concurrentDuplicatePlate(); }});
        run("parallel exits charge once", new Case() { public void run() throws Exception { concurrentExit(); }});
        run("config rejects duplicate spot IDs", new Case() { public void run() { duplicateSpots(); }});
        run("two different spots can be reserved", new Case() { public void run() { independentSpots(); }});
        System.out.println("ALL " + passed + " TESTS PASSED");
    }

    private interface Case { void run() throws Exception; }
    private static void run(String name, Case c) throws Exception {
        c.run();
        passed++;
        System.out.println("PASS: " + name);
    }

    private static final class ManualClock extends Clock {
        private volatile Instant current = Instant.parse("2026-11-01T00:00:00Z");
        public void set(Instant current) { this.current = current; }
        @Override public Instant instant() { return current; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(current, zone); }
    }

    private static final class Setup {
        final ParkingLot lot;
        final InMemoryTicketRepository repository = new InMemoryTicketRepository();
        final InMemoryPaymentGateway gateway = new InMemoryPaymentGateway();
        final ManualClock clock = new ManualClock();
        final ParkingLotService service;

        Setup(List<ParkingSpot> firstLevel, List<ParkingSpot> secondLevel,
              SpotAllocationStrategy allocation, PricingStrategy pricing) {
            List<ParkingLevel> levels = new ArrayList<ParkingLevel>();
            levels.add(new ParkingLevel(1, firstLevel));
            if (secondLevel != null) levels.add(new ParkingLevel(2, secondLevel));
            List<Gate> gates = new ArrayList<Gate>();
            gates.add(new Gate("E1", GateType.ENTRY, 1));
            gates.add(new Gate("X1", GateType.EXIT, 1));
            if (secondLevel != null) {
                gates.add(new Gate("E2", GateType.ENTRY, 2));
                gates.add(new Gate("X2", GateType.EXIT, 2));
            }
            this.lot = new ParkingLot("LOT", levels, gates);
            this.service = new ParkingLotService(lot, allocation, pricing, gateway, repository, clock);
        }
    }

    private static ParkingSpot bike(String id, int level) {
        return new ParkingSpot(id, level, SpotType.BIKE);
    }
    private static ParkingSpot compact(String id, int level) {
        return new ParkingSpot(id, level, SpotType.COMPACT);
    }
    private static ParkingSpot large(String id, int level) {
        return new ParkingSpot(id, level, SpotType.LARGE);
    }
    private static Vehicle vehicle(String id, VehicleType type) { return new Vehicle(id, type); }
    private static FixedPricingStrategy flat() { return new FixedPricingStrategy(1000, 5000, 10000); }
    private static Setup defaultSetup() {
        return new Setup(Arrays.asList(bike("B1",1),compact("C1",1),large("L1",1)),null,
                new FirstAvailableSpotStrategy(),flat());
    }
    private static void check(boolean yes, String message) {
        if (!yes) throw new AssertionError(message);
    }
    private static void expectedFailure(Runnable runnable) {
        boolean failed = false;
        try { runnable.run(); } catch (IllegalArgumentException ex) { failed = true; }
        catch (IllegalStateException ex) { failed = true; }
        check(failed, "Expected a validation failure");
    }

    private static void spotCompatibility() {
        ParkingSpot b = bike("B1",1), c = compact("C1",1), l = large("L1",1);
        check(b.canFit(VehicleType.BIKE), "Bike fits bike spot");
        check(!b.canFit(VehicleType.CAR), "Car cannot fit bike spot");
        check(c.canFit(VehicleType.BIKE), "Bike can fit compact");
        check(c.canFit(VehicleType.CAR), "Car can fit compact");
        check(!c.canFit(VehicleType.TRUCK), "Truck cannot fit compact");
        check(l.canFit(VehicleType.TRUCK), "Truck fits large");
    }
    private static void nearestGate() {
        Setup s = new Setup(Arrays.asList(compact("C1",1)),
                Arrays.asList(compact("C2",2)),new NearestEntrySpotStrategy(), flat());
        ParkingTicket t = s.service.enter(vehicle("CAR1", VehicleType.CAR),"E2");
        check(t.getLevelNumber()==2 && t.getSpotId().equals("C2"), "Should prefer gate level");
    }
    private static void firstAvailable() {
        Setup s = new Setup(Arrays.asList(large("L1",1),compact("C1",1)),
                null,new FirstAvailableSpotStrategy(),flat());
        check(s.service.enter(vehicle("C1",VehicleType.CAR),"E1").getSpotId().equals("C1"),
                "Prefer compact before large");
    }
    private static void randomCandidates() {
        Setup s=defaultSetup();
        List<ParkingSpot> candidates = new RandomSpotStrategy().orderCandidates(
                vehicle("C1",VehicleType.CAR), s.lot.requireGate("E1",GateType.ENTRY),s.lot.getAllSpots());
        check(candidates.size()==2 && candidates.contains(s.lot.getSpot("C1"))
                && candidates.contains(s.lot.getSpot("L1")), "Random candidates must be compatible");
    }
    private static void ticketContents() {
        Setup s=defaultSetup();
        ParkingTicket ticket=s.service.enter(vehicle("ab-123",VehicleType.CAR),"E1");
        check(ticket.getVehicle().getLicensePlate().equals("AB-123"), "Normalize plate");
        check(ticket.getEntryGateId().equals("E1") && ticket.getSpotId().equals("C1"),"Spot data");
        check(ticket.getLevelNumber()==1 && ticket.getStatus()==TicketStatus.ACTIVE, "Ticket status");
        check(ticket.getEntryTime().equals(s.clock.instant()), "Entry timestamp");
    }
    private static void fixedPrice() {
        Setup s=defaultSetup();
        ParkingTicket ticket = s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        s.clock.set(Instant.parse("2026-11-03T01:00:00Z"));
        Receipt r = s.service.exit(ticket.getId(),"X1");
        check(r.getAmountInPaise() == 5000, "Flat car fee");
    }
    private static void hourlyPrice() {
        Setup s = new Setup(Arrays.asList(compact("C1",1)),null,
                new FirstAvailableSpotStrategy(),new HourlyPricingStrategy(1000,5000,10000));
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        s.clock.set(Instant.parse("2026-11-01T01:00:01Z"));
        check(s.service.exit(t.getId(),"X1").getAmountInPaise()==10000,"1h 1s bills 2h");
    }
    private static void minimumHour() {
        Setup s = new Setup(Arrays.asList(compact("C1",1)),null,
                new FirstAvailableSpotStrategy(),new HourlyPricingStrategy(1000,5000,10000));
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        check(s.service.exit(t.getId(),"X1").getAmountInPaise()==5000,"Minimum 1 hour");
    }
    private static void invalidTime() {
        Setup s=defaultSetup();
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        s.clock.set(Instant.parse("2026-10-31T23:59:59Z"));
        expectedFailure(new Runnable(){public void run(){s.service.exit(t.getId(),"X1");}});
        check(!s.lot.getSpot(t.getSpotId()).isAvailable(), "Failed exit should preserve spot");
    }
    private static void releasesSpot() {
        Setup s=defaultSetup();
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        Receipt receipt=s.service.exit(t.getId(),"X1");
        check(s.lot.getSpot(t.getSpotId()).isAvailable(), "Spot should be available");
        check(t.getStatus()==TicketStatus.CLOSED && t.getReceipt().get()==receipt,"Ticket closed");
    }
    private static void duplicateExit() {
        Setup s=defaultSetup();
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        Receipt first=s.service.exit(t.getId(),"X1");
        Receipt second=s.service.exit(t.getId(),"X1");
        check(first==second && s.gateway.getUniqueChargeCount()==1,"Return original receipt once");
    }
    private static void duplicateVehicle() {
        Setup s=defaultSetup();
        s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        expectedFailure(new Runnable(){public void run(){s.service.enter(vehicle("car1",VehicleType.CAR),"E1");}});
        check(s.lot.getAvailableSpotCount()==2,"Failed duplicate should release temporary spot");
    }
    private static void sameVehicleReturns() {
        Setup s=defaultSetup();
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        s.service.exit(t.getId(),"X1");
        ParkingTicket t2=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        check(!t2.getId().equals(t.getId()),"New session gets a new ticket");
    }
    private static void fullLot() {
        Setup s=new Setup(Arrays.asList(compact("C1",1)),null,
                new FirstAvailableSpotStrategy(),flat());
        s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        expectedFailure(new Runnable(){public void run(){s.service.enter(vehicle("CAR2",VehicleType.CAR),"E1");}});
    }
    private static void wrongGate() {
        Setup s=defaultSetup();
        expectedFailure(new Runnable(){public void run(){s.service.enter(vehicle("CAR1",VehicleType.CAR),"X1");}});
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        expectedFailure(new Runnable(){public void run(){s.service.exit(t.getId(),"E1");}});
        check(t.getStatus()==TicketStatus.ACTIVE,"Invalid gate cannot charge or exit");
    }
    private static void failedPayment() {
        Setup s=defaultSetup();
        PaymentGateway gateway=new PaymentGateway() {
            @Override public PaymentResult charge(String key,long fee) {throw new IllegalStateException("Bank unavailable");}
        };
        ParkingLotService service = new ParkingLotService(s.lot,new FirstAvailableSpotStrategy(),
                flat(),gateway,s.repository,s.clock);
        ParkingTicket t=service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        expectedFailure(new Runnable(){public void run(){service.exit(t.getId(),"X1");}});
        check(t.getStatus()==TicketStatus.ACTIVE && !s.lot.getSpot(t.getSpotId()).isAvailable(),
                "Failed payment retains ticket and reservation");
    }
    private static void saveFailureRollsBack() {
        Setup s=defaultSetup();
        TicketRepository fail=new TicketRepository() {
            @Override public void save(ParkingTicket t){throw new IllegalStateException("Storage down");}
            @Override public ParkingTicket findById(String id){throw new IllegalStateException("Storage down");}
        };
        ParkingLotService service = new ParkingLotService(s.lot,new FirstAvailableSpotStrategy(),
                flat(),s.gateway,fail,s.clock);
        expectedFailure(new Runnable(){public void run(){service.enter(vehicle("CAR1",VehicleType.CAR),"E1");}});
        check(s.lot.getAvailableSpotCount()==3, "Reservation must roll back");
    }
    private static void concurrentEntry() throws Exception {
        Setup s=new Setup(Arrays.asList(compact("C1",1)),null,
                new FirstAvailableSpotStrategy(),flat());
        ExecutorService pool=Executors.newFixedThreadPool(8);
        CountDownLatch start=new CountDownLatch(1);
        List<Future<Boolean>> futures=new ArrayList<Future<Boolean>>();
        try {
            for(int i=0;i<8;i++) {
                final String id="CAR"+i;
                futures.add(pool.submit(new Callable<Boolean>() {
                    public Boolean call() throws Exception {
                        start.await();
                        try {s.service.enter(vehicle(id,VehicleType.CAR),"E1");return true;}
                        catch(IllegalStateException expected) {return false;}
                    }
                }));
            }
            start.countDown();
            int succeeded=0;
            for(Future<Boolean> future:futures) if(future.get(10,TimeUnit.SECONDS)) succeeded++;
            check(succeeded==1 && s.lot.getAvailableSpotCount()==0,"One spot, one winner");
        } finally {pool.shutdownNow();}
    }
    private static void concurrentDuplicatePlate() throws Exception {
        Setup s=new Setup(Arrays.asList(compact("C1",1),compact("C2",1)),null,
                new FirstAvailableSpotStrategy(),flat());
        ExecutorService pool=Executors.newFixedThreadPool(8);
        CountDownLatch start=new CountDownLatch(1);
        List<Future<Boolean>> futures=new ArrayList<Future<Boolean>>();
        try {
            for(int i=0;i<8;i++) {
                futures.add(pool.submit(new Callable<Boolean>() {
                    public Boolean call() throws Exception {
                        start.await();
                        try {s.service.enter(vehicle("SAME",VehicleType.CAR),"E1");return true;}
                        catch(IllegalStateException expected) {return false;}
                    }
                }));
            }
            start.countDown();
            int succeeded=0;
            for(Future<Boolean> future:futures) if(future.get(10,TimeUnit.SECONDS)) succeeded++;
            check(succeeded==1 && s.lot.getAvailableSpotCount()==1,"Same plate cannot take two spots");
        } finally {pool.shutdownNow();}
    }
    private static void concurrentExit() throws Exception {
        Setup s=new Setup(Arrays.asList(compact("C1",1)),null,
                new FirstAvailableSpotStrategy(),flat());
        ParkingTicket t=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        ExecutorService pool=Executors.newFixedThreadPool(8);
        CountDownLatch start=new CountDownLatch(1);
        List<Future<Receipt>> futures=new ArrayList<Future<Receipt>>();
        try {
            for(int i=0;i<8;i++) {
                futures.add(pool.submit(new Callable<Receipt>() {
                    public Receipt call() throws Exception {start.await();return s.service.exit(t.getId(),"X1");}
                }));
            }
            start.countDown();
            Receipt first=futures.get(0).get(10,TimeUnit.SECONDS);
            for(Future<Receipt> future:futures) {
                check(first==future.get(10,TimeUnit.SECONDS),"Exits must share receipt");
            }
            check(s.gateway.getUniqueChargeCount()==1 && s.lot.getAvailableSpotCount()==1,
                    "Must charge exactly once, then free once");
        } finally {pool.shutdownNow();}
    }
    private static void duplicateSpots() {
        expectedFailure(new Runnable(){public void run(){
            new ParkingLot("X",Arrays.asList(
                    new ParkingLevel(1,Arrays.asList(compact("DUP",1))),
                    new ParkingLevel(2,Arrays.asList(compact("DUP",2)))),
                    Arrays.asList(new Gate("E1",GateType.ENTRY,1),new Gate("X1",GateType.EXIT,1)));
        }});
    }
    private static void independentSpots() {
        Setup s=new Setup(Arrays.asList(compact("C1",1),compact("C2",1)),null,
                new FirstAvailableSpotStrategy(),flat());
        ParkingTicket a=s.service.enter(vehicle("CAR1",VehicleType.CAR),"E1");
        ParkingTicket b=s.service.enter(vehicle("CAR2",VehicleType.CAR),"E1");
        check(!a.getSpotId().equals(b.getSpotId()) && s.lot.getAvailableSpotCount()==0,
                "Two distinct spots reserved independently");
    }
}
