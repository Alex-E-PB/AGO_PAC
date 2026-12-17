package org.example;

/**
 * Symmetric 27x17 maze split into 4 algorithm rooms plus a central key tunnel.
 */
public class MazeMap {
    public static final int COLUMNS = 27;
    public static final int ROWS = 17;
    public static final int TILE = 32;
    public static final int TUNNEL_ROW = 8;
    public static final int KEY_COL = 13;
    public static final int KEY_ROW = 8;

    private static final String[] LAYOUT = {
            "###########################",
            "#o..........###..........o#",
            "#.#.#####.#.###.#.#####.#.#",
            "#.#.#####.#.###.#.#####.#.#",
            "#...........   ...........#",
            "#.##.###.#.#####.#.###.##.#",
            "#.....#.....   .....#.....#",
            "####.###.##     ##.###.####",
            "T                         T",
            "####.###.##     ##.###.####",
            "#.....#.....   .....#.....#",
            "#.##.###.#.#####.#.###.##.#",
            "#...........   ...........#",
            "#.#.#####.#.###.#.#####.#.#",
            "#.#.#####.#.###.#.#####.#.#",
            "#o..........###..........o#",
            "###########################"
    };

    private final boolean[][] walls = new boolean[ROWS][COLUMNS];
    private final boolean[][] pellets = new boolean[ROWS][COLUMNS];
    private final boolean[][] powerPellets = new boolean[ROWS][COLUMNS];

    public MazeMap() {
        for (int r = 0; r < ROWS; r++) {
            String line = LAYOUT[r];
            for (int c = 0; c < COLUMNS; c++) {
                char ch = line.charAt(c);
                walls[r][c] = (ch == '#');
                pellets[r][c] = (ch == '.');
                powerPellets[r][c] = (ch == 'o');
            }
        }
    }

    public boolean isWall(int row, int col) {
        if (row == TUNNEL_ROW && (col < 0 || col >= COLUMNS)) {
            return false;
        }
        if (row < 0 || row >= ROWS || col < 0 || col >= COLUMNS) {
            return true;
        }
        return walls[row][col];
    }

    public boolean isWalkable(int row, int col) {
        return !isWall(row, col);
    }

    public boolean hasPellet(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLUMNS) return false;
        return pellets[row][col];
    }

    public boolean hasPowerPellet(int row, int col) {
        if (row < 0 || row >= ROWS || col < 0 || col >= COLUMNS) return false;
        return powerPellets[row][col];
    }

    public void consumePellet(int row, int col) {
        pellets[row][col] = false;
    }

    public void consumePowerPellet(int row, int col) {
        powerPellets[row][col] = false;
    }

    public int countPelletsInRoom(AlgorithmType type) {
        int total = 0;
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                if ((pellets[r][c] || powerPellets[r][c]) && getRoomType(r, c) == type) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Determines which algorithm room a maze cell belongs to. */
    public AlgorithmType getRoomType(int row, int col) {
        if (row == TUNNEL_ROW || col == 13) return AlgorithmType.NONE;
        if ((row == 7 || row == 9) && col >= 11 && col <= 15) return AlgorithmType.NONE;
        if ((row == 4 || row == 6 || row == 10 || row == 12) && col >= 12 && col <= 14) {
            return AlgorithmType.NONE;
        }

        if (row <= 7 && col <= 12) return AlgorithmType.BUBBLE_SORT;
        if (row <= 7 && col >= 14) return AlgorithmType.SELECTION_SORT;
        if (row >= 9 && col <= 12) return AlgorithmType.INSERTION_SORT;
        if (row >= 9 && col >= 14) return AlgorithmType.SHELL_SORT;
        return AlgorithmType.NONE;
    }

    /** Returns true if a wall tile belongs to one of the 4 mini-visualizer boxes. */
    public boolean isVisualizerBox(int row, int col) {
        boolean q1 = (row >= 2 && row <= 3 && col >= 4 && col <= 8);
        boolean q2 = (row >= 2 && row <= 3 && col >= 18 && col <= 22);
        boolean q3 = (row >= 13 && row <= 14 && col >= 4 && col <= 8);
        boolean q4 = (row >= 13 && row <= 14 && col >= 18 && col <= 22);
        return q1 || q2 || q3 || q4;
    }
}