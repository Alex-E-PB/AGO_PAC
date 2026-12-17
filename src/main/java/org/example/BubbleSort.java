package org.example;

/**
 * Step-by-step Bubble Sort with early exit if no swaps occur in a pass.
 */
public class BubbleSort extends SortingAlgorithm {
    private int i;
    private int j;
    private boolean swapped;

    public BubbleSort(int[] initialArray) {
        super(AlgorithmType.BUBBLE_SORT, initialArray);
        resetSpecific();
    }

    @Override
    protected void resetSpecific() {
        i = 0;
        j = 0;
        swapped = false;
    }

    @Override
    public boolean executeStep() {
        if (completed) return false;
        int n = array.length;

        if (i >= n - 1) {
            completed = true;
            indexA = -1;
            indexB = -1;
            statusMessage = "Bubble Sort completed.";
            return false;
        }

        indexA = j;
        indexB = j + 1;
        comparisons++;

        if (array[j] > array[j + 1]) {
            int larger = array[j];
            int smaller = array[j + 1];
            swap(j, j + 1);
            swapped = true;
            statusMessage = "Swaps " + larger + " and " + smaller + " (bubbling up)";
        } else {
            statusMessage = "Compares " + array[j] + " <= " + array[j + 1] + " (no swap)";
        }

        j++;
        if (j >= n - 1 - i) {
            if (!swapped) {
                completed = true;
                indexA = -1;
                indexB = -1;
                statusMessage = "Bubble Sort finished early (no swaps).";
                return true;
            }
            swapped = false;
            j = 0;
            i++;
            if (i >= n - 1) {
                completed = true;
                indexA = -1;
                indexB = -1;
                statusMessage = "Bubble Sort completed.";
            }
        }
        return true;
    }

    /** Starting index from which elements are permanently sorted at the end. */
    public int getSortedStart() {
        return completed ? 0 : Math.max(0, array.length - i);
    }
}
