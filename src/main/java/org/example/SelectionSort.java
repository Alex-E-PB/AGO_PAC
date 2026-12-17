package org.example;

/**
 * Step-by-step Selection Sort: scans for the minimum and performs 1 swap per pass.
 */
public class SelectionSort extends SortingAlgorithm {
    private int i;
    private int j;
    private int minIdx;

    public SelectionSort(int[] initialArray) {
        super(AlgorithmType.SELECTION_SORT, initialArray);
        resetSpecific();
    }

    @Override
    protected void resetSpecific() {
        i = 0;
        j = 1;
        minIdx = 0;
    }

    @Override
    public boolean executeStep() {
        if (completed) return false;
        int n = array.length;

        if (i >= n - 1) {
            completed = true;
            indexA = -1;
            indexB = -1;
            statusMessage = "Selection Sort completed.";
            return false;
        }

        if (j < n) {
            indexA = minIdx;
            indexB = j;
            comparisons++;
            if (array[j] < array[minIdx]) {
                minIdx = j;
                indexA = minIdx;
                statusMessage = "New minimum found: " + array[minIdx] + " at [" + minIdx + "]";
            } else {
                statusMessage = "Scans [" + j + "]=" + array[j] + " (min=" + array[minIdx] + ")";
            }
            j++;
        } else {
            if (minIdx != i) {
                int placed = array[minIdx];
                swap(i, minIdx);
                statusMessage = "Places minimum " + placed + " at [" + i + "]";
            } else {
                statusMessage = "Minimum " + array[i] + " is already at [" + i + "]";
            }
            indexA = i;
            indexB = minIdx;
            i++;
            minIdx = i;
            j = i + 1;

            if (i >= n - 1) {
                completed = true;
                indexA = -1;
                indexB = -1;
                statusMessage = "Selection Sort completed.";
            }
        }
        return true;
    }

    public int getMinIdx() { return minIdx; }
    public int getSortedLimit() { return completed ? array.length : i; }
}