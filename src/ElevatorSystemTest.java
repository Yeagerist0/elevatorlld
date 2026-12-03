import controller.ElevatorController;
import enums.Direction;
import models.ElevatorCar;
import models.FloorSensor;
import models.InternalPanel;
import strategies.NearestElevatorStrategy;
import strategies.DirectionalLookStrategy;
import strategies.OddEvenFloorStrategy;

import java.util.List;

public class ElevatorSystemTest {
    public static void main(String[] args) {
        ElevatorController ctrl = ElevatorController.create(NearestElevatorStrategy.create());
        for (int i = 0; i <= 6; i++) {
            ctrl.addFloor(i);
        }
        ElevatorCar c1 = ElevatorCar.create(1, 0, 700);
        ElevatorCar c2 = ElevatorCar.create(2, 5, 700);
        ctrl.addElevator(c1);
        ctrl.addElevator(c2);

        // Unmodifiable list and null-strategy guards
        boolean threwNull = false;
        try {
            ctrl.setStrategy(null);
        } catch (NullPointerException expected) {
            threwNull = true;
        }
        assert threwNull : "Expected NullPointerException on null strategy";

        boolean threwMut = false;
        try {
            ctrl.getElevators().add(ElevatorCar.create(99, 0, 500));
        } catch (UnsupportedOperationException expected) {
            threwMut = true;
        }
        assert threwMut : "getElevators() should be unmodifiable";

        // Nearest strategy prefers c2 at floor 5 for request on floor 4
        ElevatorCar picked = NearestElevatorStrategy.create().selectElevator(List.of(c1, c2), 4, Direction.UP);
        assert picked == c2 : "Expected nearest elevator c2";

        // Maintenance car must be skipped
        ctrl.setElevatorMaintenance(2, true);
        ElevatorCar fallback = NearestElevatorStrategy.create().selectElevator(List.of(c1, c2), 4, Direction.UP);
        assert fallback == c1 : "Expected operational car c1 when c2 is under maintenance";

        // OddEven strategy falls back when odd car is offline
        ctrl.setElevatorMaintenance(2, false);
        ctrl.setElevatorMaintenance(1, true);
        ElevatorCar oddFallback = OddEvenFloorStrategy.create().selectElevator(List.of(c1, c2), 3, Direction.UP);
        assert oddFallback == c2 : "Expected fallback to c2 when odd car c1 is unavailable";

        // Empty elevator lists return null safely
        assert NearestElevatorStrategy.create().selectElevator(List.of(), 1, Direction.UP) == null;
        assert OddEvenFloorStrategy.create().selectElevator(null, 1, Direction.UP) == null;

        // Overloaded cabin blocks departure until load drops within weight limit
        ctrl.setElevatorMaintenance(1, false);
        c1.getWeightSensor().detectWeight(850);
        c1.addDestination(3);
        assert c1.getCurrentFloor() == 0 : "Overloaded elevator must not depart";
        c1.getWeightSensor().detectWeight(600);
        assert c1.getCurrentFloor() == 3 : "Elevator should depart once load is safe";

        // Negative weight sensor reading is rejected
        boolean threwNegWeight = false;
        try {
            c1.getWeightSensor().detectWeight(-5);
        } catch (IllegalArgumentException expected) {
            threwNegWeight = true;
        }
        assert threwNegWeight : "Expected IllegalArgumentException on negative weight";

        // FloorSensor deduplicates observers and InternalPanel rejects null car
        FloorSensor fs = FloorSensor.create(0);
        fs.addObserver(null);
        fs.addObserver(c1);
        fs.addObserver(c1);
        boolean threwNullPanel = false;
        try {
            InternalPanel.create(null, List.of(0, 1));
        } catch (NullPointerException expected) {
            threwNullPanel = true;
        }
        assert threwNullPanel : "Expected NullPointerException for null ElevatorCar";

        boolean threwBadLimit = false;
        try { ElevatorCar.create(9, 0, 0); } catch (IllegalArgumentException e) { threwBadLimit = true; }
        assert threwBadLimit : "Expected IllegalArgumentException for zero weightLimit";

        c1.setDoorObstructed(true);
        c1.addDestination(5);
        assert c1.getCurrentFloor() == 3 : "Obstructed door must block departure";
        assert c1.countPendingStops() == 1;
        c1.setDoorObstructed(false);
        c1.addDestination(5);
        assert c1.getCurrentFloor() == 5;

        boolean threwBadFloor = false;
        try { ctrl.handleExternalRequest(99, Direction.UP); } catch (IllegalArgumentException e) { threwBadFloor = true; }
        assert threwBadFloor : "Expected IllegalArgumentException on unknown floor";
        ctrl.emergencyRecallAll(0);
        assert c1.getCurrentFloor() == 0 && c1.countPendingStops() == 0;

        ctrl.setStrategy(DirectionalLookStrategy.create());
        assert ctrl.countOperationalElevators() == 2;
        c2.addDestination(5);
        ElevatorCar looked = DirectionalLookStrategy.create().selectElevator(List.of(c1, c2), 4, Direction.DOWN);
        assert looked == c2;

        boolean threwDupCar = false;
        try { ctrl.addElevator(ElevatorCar.create(1, 0, 500)); } catch (IllegalArgumentException e) { threwDupCar = true; }
        assert threwDupCar : "Expected IllegalArgumentException on duplicate elevator ID";

        System.out.println("ElevatorSystemTest passed.");
    }
}
