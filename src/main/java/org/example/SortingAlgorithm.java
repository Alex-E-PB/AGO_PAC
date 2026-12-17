package org.example;

import java.util.Arrays;

/**
 * Abstract base class for all 4 sorting algorithms.
 * Executes ONE real algorithmic step per call so it can be visualized in-game.
 */
public abstract class SortingAlgorithm {
    protected final AlgorithmType type;
    protected int[] array;
    protected int comparisons;
    protected int swaps;
    protected int indexA = -1;
    protected int indexB = -1;
    protected boolean completed;
    protected String statusMessage = "Ready to sort";

    protected SortingAlgorithm(AlgorithmType type, int[] initialArray) {
        this.type = type;
        this.array = Arrays.copyOf(initialArray, initialArray.length);
    }

    /** Executes a single algorithmic step. Returns true if progress was made. */
    public abstract boolean executeStep();

    /** Resets internal pointers specific to each subclass. */
    protected abstract void resetSpecific();

    public void reset(int[] newArray) {
        this.array = Arrays.copyOf(newArray, newArray.length);
        this.comparisons = 0;
        this.swaps = 0;
        this.indexA = -1;
        this.indexB = -1;
        this.completed = (this.array.length <= 1);
        this.statusMessage = completed ? "Already sorted" : "Ready to sort";
        resetSpecific();
    }

    protected void swap(int i, int j) {
        int temp = array[i];
        array[i] = array[j];
        array[j] = temp;
        swaps++;
    }

    public AlgorithmType getType() { return type; }
    public int[] getArray() { return array; }
    public int getComparisons() { return comparisons; }
    public int getSwaps() { return swaps; }
    public int getIndexA() { return indexA; }
    public int getIndexB() { return indexB; }
    public boolean isCompleted() { return completed; }
    public String getStatusMessage() { return statusMessage; }
}