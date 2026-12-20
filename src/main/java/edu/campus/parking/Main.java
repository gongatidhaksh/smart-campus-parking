package edu.campus.parking;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;

public class Main {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final ParkingLot lot = new ParkingLot("North Campus", new BigDecimal("20.00"));
    private final Scanner input = new Scanner(System.in);

    public static void main(String[] args) {
        new Main().run();
    }

    private void run() {
        lot.addSpace("A-01", VehicleType.CAR);
        lot.addSpace("A-02", VehicleType.CAR);
        lot.addSpace("B-01", VehicleType.MOTORCYCLE);
        lot.addSpace("C-01", VehicleType.BICYCLE);
        System.out.println("Smart Campus Parking — " + lot.name());
        boolean running = true;
        while (running) {
            printMenu();
            switch (read("Choose an option: ")) {
                case "1" -> showAvailability();
                case "2" -> parkVehicle();
                case "3" -> releaseVehicle();
                case "4" -> showActiveSessions();
                case "5" -> showRates();
                case "0" -> running = false;
                default -> System.out.println("Please choose one of the listed options.");
            }
            System.out.println();
        }
        System.out.println("Parking system closed.");
    }

    private void printMenu() {
        System.out.println("1. View available spaces\n2. Park a vehicle\n3. Exit and calculate fee\n4. View parked vehicles\n5. View parking rates\n0. Quit");
    }

    private void showAvailability() {
        System.out.println("Space       Type         Status");
        for (ParkingSpace space : lot.spaces()) {
            System.out.printf("%-11s %-12s %s%n", space.id(), space.type(), space.isAvailable() ? "Available" : "Occupied");
        }
        System.out.printf("Available: %d/%d%n", lot.availableCount(), lot.spaces().size());
    }

    private void parkVehicle() {
        String plate = read("Vehicle plate: ").toUpperCase(Locale.ROOT);
        String owner = read("Campus member name: ");
        VehicleType type = readType();
        try {
            ParkingTicket ticket = lot.park(plate, owner, type);
            System.out.println("Vehicle parked. Space: " + ticket.spaceId() + " | Ticket: " + ticket.id()
                    + " | Entry: " + ticket.entryTime().format(TIME_FORMAT));
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getMessage());
        }
    }

    private void releaseVehicle() {
        String plate = read("Vehicle plate: ").toUpperCase(Locale.ROOT);
        try {
            ParkingReceipt receipt = lot.release(plate);
            System.out.println("Vehicle exited. Space: " + receipt.spaceId());
            System.out.println("Duration: " + receipt.billableHours() + " hour(s) | Fee: " + money(receipt.fee()));
        } catch (IllegalArgumentException ex) {
            System.out.println(ex.getMessage());
        }
    }

    private void showActiveSessions() {
        List<ParkingTicket> tickets = lot.activeTickets();
        if (tickets.isEmpty()) {
            System.out.println("No vehicles are currently parked.");
            return;
        }
        System.out.println("Plate        Owner                  Type         Space   Entry time");
        for (ParkingTicket ticket : tickets) {
            System.out.printf("%-12s %-22s %-12s %-7s %s%n", ticket.vehicle().plate(), ticket.vehicle().owner(),
                    ticket.vehicle().type(), ticket.spaceId(), ticket.entryTime().format(TIME_FORMAT));
        }
    }

    private void showRates() {
        System.out.println("Rate: " + money(lot.hourlyRate()) + " per hour. Every started hour is charged; the first hour is not free.");
        System.out.println("Supported vehicle types: CAR, MOTORCYCLE, BICYCLE.");
    }

    private VehicleType readType() {
        while (true) {
            String value = read("Vehicle type (CAR/MOTORCYCLE/BICYCLE): ").toUpperCase(Locale.ROOT);
            try {
                return VehicleType.valueOf(value);
            } catch (IllegalArgumentException ex) {
                System.out.println("Enter CAR, MOTORCYCLE, or BICYCLE.");
            }
        }
    }

    private String read(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

    private static String money(BigDecimal amount) {
        return "₹" + amount.setScale(2);
    }

    enum VehicleType { CAR, MOTORCYCLE, BICYCLE }

    record Vehicle(String plate, String owner, VehicleType type) {
        Vehicle {
            if (plate == null || plate.isBlank()) throw new IllegalArgumentException("Vehicle plate is required.");
            if (owner == null || owner.isBlank()) throw new IllegalArgumentException("Campus member name is required.");
            if (type == null) throw new IllegalArgumentException("Vehicle type is required.");
        }
    }

    static final class ParkingSpace {
        private final String id;
        private final VehicleType type;
        private ParkingTicket currentTicket;

        ParkingSpace(String id, VehicleType type) { this.id = id; this.type = type; }
        String id() { return id; }
        VehicleType type() { return type; }
        boolean isAvailable() { return currentTicket == null; }
    }

    record ParkingTicket(String id, Vehicle vehicle, String spaceId, LocalDateTime entryTime) { }
    record ParkingReceipt(String spaceId, long billableHours, BigDecimal fee) { }

    static final class ParkingLot {
        private final String name;
        private final BigDecimal hourlyRate;
        private final Map<String, ParkingSpace> spaces = new TreeMap<>();
        private final Map<String, ParkingTicket> activeByPlate = new TreeMap<>();
        private long nextTicket = 1;

        ParkingLot(String name, BigDecimal hourlyRate) {
            this.name = name;
            this.hourlyRate = hourlyRate;
        }

        String name() { return name; }
        BigDecimal hourlyRate() { return hourlyRate; }
        List<ParkingSpace> spaces() { return new ArrayList<>(spaces.values()); }
        int availableCount() { return (int) spaces.values().stream().filter(ParkingSpace::isAvailable).count(); }
        List<ParkingTicket> activeTickets() {
            return activeByPlate.values().stream().sorted(Comparator.comparing(t -> t.vehicle().plate())).toList();
        }

        void addSpace(String id, VehicleType type) {
            if (spaces.putIfAbsent(id, new ParkingSpace(id, type)) != null)
                throw new IllegalArgumentException("Duplicate parking space: " + id);
        }

        ParkingTicket park(String plate, String owner, VehicleType type) {
            String normalized = plate == null ? "" : plate.trim().toUpperCase(Locale.ROOT);
            if (activeByPlate.containsKey(normalized)) throw new IllegalArgumentException("This vehicle is already parked.");
            Vehicle vehicle = new Vehicle(normalized, owner == null ? "" : owner.trim(), type);
            ParkingSpace space = spaces.values().stream()
                    .filter(ParkingSpace::isAvailable).filter(s -> s.type() == type).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("No available " + type + " spaces."));
            ParkingTicket ticket = new ParkingTicket("P%05d".formatted(nextTicket++), vehicle, space.id(), LocalDateTime.now());
            space.currentTicket = ticket;
            activeByPlate.put(vehicle.plate(), ticket);
            return ticket;
        }

        ParkingReceipt release(String plate) {
            String normalized = plate == null ? "" : plate.trim().toUpperCase(Locale.ROOT);
            ParkingTicket ticket = activeByPlate.remove(normalized);
            if (ticket == null) throw new IllegalArgumentException("No active parking session found for that plate.");
            ParkingSpace space = spaces.get(ticket.spaceId());
            space.currentTicket = null;
            long minutes = Math.max(0, Duration.between(ticket.entryTime(), LocalDateTime.now()).toMinutes());
            long hours = Math.max(1, (minutes + 59) / 60);
            return new ParkingReceipt(space.id(), hours, hourlyRate.multiply(BigDecimal.valueOf(hours)));
        }
    }
}
