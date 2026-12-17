package org.example;

/**
 * Represents one of the 4 rooms on the map and links its pellets to its algorithm.
 */
public class AlgorithmRoom {
    private final SortingAlgorithm algorithm;
    private final int boxStartCol;
    private final int boxStartRow;
    private int totalPellets;
    private int remainingPellets;
    private boolean completed;

    public AlgorithmRoom(SortingAlgorithm algorithm, int boxStartCol, int boxStartRow, int totalPellets) {
        this.algorithm = algorithm;
        this.boxStartCol = boxStartCol;
        this.boxStartRow = boxStartRow;
        this.totalPellets = totalPellets;
        this.remainingPellets = totalPellets;
        this.completed = false;
    }

    /**
     * Called each time Pac-Man eats a pellet inside this room.
     * Returns how many swaps/shifts occurred during this turn.
     */
    public int recordPelletEaten(int stepsPerPellet) {
        if (remainingPellets > 0) {
            remainingPellets--;
        }

        int swapsBefore = algorithm.getSwaps();
        for (int s = 0; s < stepsPerPellet && !algorithm.isCompleted(); s++) {
            algorithm.executeStep();
        }

        // When all pellets in the room are cleared, finish any remaining steps
        if (remainingPellets == 0) {
            while (!algorithm.isCompleted()) {
                algorithm.executeStep();
            }
            completed = true;
        }
        return algorithm.getSwaps() - swapsBefore;
    }

    public SortingAlgorithm getAlgorithm() { return algorithm; }
    public AlgorithmType getType() { return algorithm.getType(); }
    public int getBoxStartCol() { return boxStartCol; }
    public int getBoxStartRow() { return boxStartRow; }
    public int getTotalPellets() { return totalPellets; }
    public int getRemainingPellets() { return remainingPellets; }
    public boolean isCompleted() { return completed; }
    public int getEatenPellets() { return totalPellets - remainingPellets; }
}