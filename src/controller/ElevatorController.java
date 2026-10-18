package controller;

import enums.Direction;
import interfaces.ElevatorSelectionStrategy;
import interfaces.ExternalRequestHandler;
import models.ElevatorCar;
import models.Floor;
import models.InternalPanel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Central controller for the elevator system.
 *
 * Responsibilities:
 *   - Maintains the list of elevators and floors
 *   - Implements ExternalRequestHandler: receives outside-button events and
 *     dispatches exactly ONE elevator via the pluggable ElevatorSelectionStrategy
 *   - Allows runtime strategy swapping (setStrategy)
 *   - Exposes operator-level controls (maintenance, addFloor)
 */
public class ElevatorController implements ExternalRequestHandler {

    private final List<ElevatorCar>      elevators;
    private final TreeMap<Integer, Floor> floors;       // sorted by floor number
    private ElevatorSelectionStrategy    strategy;

    private ElevatorController(ElevatorSelectionStrategy strategy) {
        this.elevators = new ArrayList<>();
        this.floors    = new TreeMap<>();
        this.strategy  = Objects.requireNonNull(strategy, "strategy must not be null");
    }

    public static ElevatorController create(ElevatorSelectionStrategy strategy) {
        return new ElevatorController(strategy);
    }

    // ── Building setup ────────────────────────────────────────────────────────

    /** Registers a floor and installs its outside buttons pointing back to this controller. */
    public void addFloor(int floorNumber) {
        if (floors.containsKey(floorNumber)) {
            throw new IllegalArgumentException("Floor already registered: " + floorNumber);
        }
        floors.put(floorNumber, Floor.create(floorNumber, this));
        System.out.println("  Floor " + floorNumber + " added.");
    }

    /**
     * Registers an elevator and wires its InternalPanel with the current floor list.
     * Must be called after all initial floors are added.
     */
    public void addElevator(ElevatorCar car) {
        Objects.requireNonNull(car, "car must not be null");
        for (ElevatorCar existing : elevators) {
            if (existing.getId() == car.getId()) {
                throw new IllegalArgumentException("Duplicate elevator id: " + car.getId());
            }
        }
        List<Integer> floorNums = new ArrayList<>(floors.keySet());
        InternalPanel panel = InternalPanel.create(car, floorNums);
        car.setInternalPanel(panel);
        elevators.add(car);
        System.out.println("  Elevator " + car.getId() + " registered.");
    }

    // ── ExternalRequestHandler ────────────────────────────────────────────────

    /**
     * Called by outside buttons. Strategy selects exactly one elevator to dispatch.
     */
    @Override
    public void handleExternalRequest(int floor, Direction direction) {
        if (!floors.containsKey(floor)) {
            throw new IllegalArgumentException("Unregistered floor: " + floor);
        }
        ElevatorCar selected = strategy.selectElevator(elevators, floor, direction);
        if (selected == null) {
            System.out.println("  [Controller] No operational elevator available!");
            return;
        }
        System.out.println("  [Controller] Dispatching Elevator " + selected.getId()
            + " to floor " + floor + " (" + direction + ")");
        selected.addDestination(floor);
    }

    // ── Strategy swap ─────────────────────────────────────────────────────────

    public void setStrategy(ElevatorSelectionStrategy strategy) {
        this.strategy = Objects.requireNonNull(strategy, "strategy must not be null");
        System.out.println("  [Controller] Strategy -> " + this.strategy.getClass().getSimpleName());
    }

    // ── Operator controls ─────────────────────────────────────────────────────

    public void setElevatorMaintenance(int elevatorId, boolean inMaintenance) {
        for (ElevatorCar car : elevators) {
            if (car.getId() == elevatorId) {
                car.setMaintenance(inMaintenance);
                return;
            }
        }
        System.out.println("  Elevator " + elevatorId + " not found.");
    }

    // ── Accessors ─────────────────────────────────────────────────────────────

    public void emergencyRecallAll(int safeFloor) {
        if (!floors.containsKey(safeFloor)) {
            throw new IllegalArgumentException("Invalid safeFloor: " + safeFloor);
        }
        for (ElevatorCar car : elevators) {
            car.emergencyRecall(safeFloor);
        }
    }

    public long countOperationalElevators() {
        return elevators.stream().filter(ElevatorCar::isOperational).count();
    }

    public Floor            getFloor(int n)     { return floors.get(n); }
    public List<ElevatorCar> getElevators()     { return Collections.unmodifiableList(elevators); }

    public void printStatus() {
        System.out.println("\n──── System Status ────");
        elevators.forEach(System.out::println);
        System.out.println("──────────────────────\n");
    }
}
