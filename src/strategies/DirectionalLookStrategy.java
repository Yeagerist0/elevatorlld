package strategies;

import enums.Direction;
import enums.ElevatorState;
import interfaces.ElevatorSelectionStrategy;
import models.ElevatorCar;
import java.util.List;

public class DirectionalLookStrategy implements ElevatorSelectionStrategy {
    private DirectionalLookStrategy() {}

    public static DirectionalLookStrategy create() {
        return new DirectionalLookStrategy();
    }

    @Override
    public ElevatorCar selectElevator(List<ElevatorCar> elevators, int targetFloor, Direction direction) {
        if (elevators == null || elevators.isEmpty()) return null;
        ElevatorCar best = null;
        int bestScore = Integer.MAX_VALUE;
        for (ElevatorCar car : elevators) {
            if (!car.isOperational() || car.getCurrentWeight() > car.getWeightLimit()) continue;
            int dist = Math.abs(car.getCurrentFloor() - targetFloor);
            boolean aligned = car.getState() == ElevatorState.IDLE
                || (direction == Direction.UP && car.getCurrentFloor() <= targetFloor)
                || (direction == Direction.DOWN && car.getCurrentFloor() >= targetFloor);
            int score = aligned ? dist : dist + 100;
            if (score < bestScore) {
                bestScore = score;
                best = car;
            }
        }
        return best;
    }
}
