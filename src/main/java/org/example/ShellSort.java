package org.example;

/**
 * Step-by-step Shell Sort: insertion sort across shrinking gaps (n/2, n/4, ..., 1).
 */
public class ShellSort extends SortingAlgorithm {
    private int gap;
    private int i;
    private int j;
    private int temp;
    private boolean pickingTemp;

    public ShellSort(int[] initialArray) {
        super(AlgorithmType.SHELL_SORT, initialArray);
        resetSpecific();
    }

    @Override
    protected void resetSpecific() {
        gap = array.length / 2;
        i = gap;
        j = 0;
        temp = 0;
        pickingTemp = true;
        if (gap <= 0) {
            completed = true;
        }
    }

    @Override
    public boolean executeStep() {
        if (completed) return false;
        int n = array.length;

        if (gap <= 0) {
            completed = true;
            indexA = -1;
            indexB = -1;
            statusMessage = "Shell Sort completed.";
            return false;
        }

        if (i < n) {
            if (pickingTemp) {
                temp = array[i];
                j = i;
                pickingTemp = false;
                indexA = (i - gap >= 0) ? i - gap : i;
                indexB = i;
                statusMessage = "Gap=" + gap + ": picks " + temp + " from [" + i + "]";
                return true;
            }

            if (j >= gap) {
                comparisons++;
                indexA = j - gap;
                indexB = j;
                if (array[j - gap] > temp) {
                    array[j] = array[j - gap];
                    swaps++;
                    statusMessage = "Gap=" + gap + ": jumps " + array[j - gap] + " to [" + j + "]";
                    j -= gap;
                    return true;
                }
            }

            array[j] = temp;
            indexA = j;
            indexB = i;
            statusMessage = "Gap=" + gap + ": places " + temp + " at [" + j + "]";
            i++;
            pickingTemp = true;
            return true;
        } else {
            gap /= 2;
            if (gap <= 0) {
                completed = true;
                indexA = -1;
                indexB = -1;
                statusMessage = "Shell Sort completed.";
            } else {
                i = gap;
                pickingTemp = true;
                indexA = -1;
                indexB = -1;
                statusMessage = "Shrinks gap: new Gap = " + gap;
            }
            return true;
        }
    }

    public int getGap() { return gap; }
}
