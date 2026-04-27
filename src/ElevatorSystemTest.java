import controller.ElevatorController;
import enums.Direction;
import models.ElevatorCar;
import strategies.NearestElevatorStrategy;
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

        System.out.println("ElevatorSystemTest passed.");
    }
}
