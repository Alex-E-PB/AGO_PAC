package org.example;
import java.awt.Color;

public enum AlgorithmType {
    BUBBLE_SORT(
            "Bubble Sort",
            "BUBBLE",
            "Compares neighbors (j and j+1), bubbling the largest to the end.",
            "Power: Swap streak (+5 to +25 pts) + bubble pop.",
            "O(n^2)",
            new Color(0, 188, 212),
            new Color(12, 42, 52)
    ),
    SELECTION_SORT(
            "Selection Sort",
            "SELECTION",
            "Scans for the minimum and places it at the start of each pass.",
            "Power: New min +5 pts; placing min freezes 0.65s.",
            "O(n^2)",
            new Color(255, 160, 0),
            new Color(52, 34, 8)
    ),
    INSERTION_SORT(
            "Insertion Sort",
            "INSERTION",
            "Picks each key and slides it into the already sorted section.",
            "Power: Shift = +30% speed (1.8s); key fit = +15.",
            "O(n^2)",
            new Color(0, 200, 83),
            new Color(10, 44, 24)
    ),
    SHELL_SORT(
            "Shell Sort (Gap)",
            "SHELL",
            "Sorts with gaps halved each pass (n/2, n/4, ..., 1).",
            "Power: Gap>1 slows ghosts; gap shrink = +30 pts.",
            "~O(n^1.3)",
            new Color(186, 104, 200),
            new Color(40, 18, 50)
    ),
    NONE(
            "Central Zone - Key Vault",
            "CENTRAL",
            "Complete all 4 rooms to unlock the key and advance.",
            "Tip: Use the side warp tunnels to escape.",
            "-",
            new Color(144, 164, 174),
            new Color(24, 30, 40)
    );

    public final String name;
    public final String shortName;
    public final String description;
    public final String gameEffect;
    public final String complexity;
    public final Color borderColor;
    public final Color backgroundColor;

    AlgorithmType(String name, String shortName, String description,
                  String gameEffect, String complexity, Color borderColor, Color backgroundColor) {
        this.name = name;
        this.shortName = shortName;
        this.description = description;
        this.gameEffect = gameEffect;
        this.complexity = complexity;
        this.borderColor = borderColor;
        this.backgroundColor = backgroundColor;
    }
}