package org.example;

/**
 * Step-by-step Insertion Sort: extracts a key and shifts larger elements right.
 */
public class InsertionSort extends SortingAlgorithm {
    private int i;
    private int j;
    private int key;
    private boolean pickingKey;

    public InsertionSort(int[] initialArray) {
        super(AlgorithmType.INSERTION_SORT, initialArray);
        resetSpecific();
    }

    @Override
    protected void resetSpecific() {
        i = 1;
        j = 0;
        pickingKey = true;
        key = array.length > 1 ? array[1] : 0;
    }

    @Override
    public boolean executeStep() {
        if (completed) return false;
        int n = array.length;

        if (i >= n) {
            completed = true;
            indexA = -1;
            indexB = -1;
            statusMessage = "Insertion Sort completed.";
            return false;
        }

        if (pickingKey) {
            key = array[i];
            j = i - 1;
            pickingKey = false;
            indexA = i;
            indexB = j;
            statusMessage = "Picks key " + key + " from [" + i + "] to insert";
            return true;
        }

        if (j >= 0) {
            comparisons++;
            indexA = j;
            indexB = j + 1;
            if (array[j] > key) {
                array[j + 1] = array[j];
                swaps++;
                statusMessage = "Shifts " + array[j] + " to [" + (j + 1) + "] to make room";
                j--;
                return true;
            }
        }

        array[j + 1] = key;
        indexA = j + 1;
        indexB = i;
        statusMessage = "Inserts key " + key + " at [" + (j + 1) + "]";
        i++;
        pickingKey = true;

        if (i >= n) {
            completed = true;
            indexA = -1;
            indexB = -1;
            statusMessage = "Insertion Sort completed.";
        }
        return true;
    }

    public int getKey() { return key; }
    public boolean isInserting() { return !completed && !pickingKey; }
    public int getSortedLimit() { return completed ? array.length : i; }
}