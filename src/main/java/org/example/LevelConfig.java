package org.example;

/**
 * Progressive, beginner-friendly difficulty configuration for all 4 levels.
 * Starts very easy at Level 1 and gradually ramps up through Level 4.
 */
public class LevelConfig {
    public final int levelNumber;
    public final String label;
    public final int numGhosts;
    public final double pacmanSpeed;
    public final double ghostSpeed;
    public final int arraySize;
    public final long powerPelletDurationMs;
    public final int stepsPerPellet;

    public LevelConfig(int levelNumber, String label, int numGhosts,
                       double pacmanSpeed, double ghostSpeed,
                       int arraySize, long powerPelletDurationMs, int stepsPerPellet) {
        this.levelNumber = levelNumber;
        this.label = label;
        this.numGhosts = numGhosts;
        this.pacmanSpeed = pacmanSpeed;
        this.ghostSpeed = ghostSpeed;
        this.arraySize = arraySize;
        this.powerPelletDurationMs = powerPelletDurationMs;
        this.stepsPerPellet = stepsPerPellet;
    }

    public static LevelConfig get(int level) {
        switch (level) {
            case 1:
                // 1 very slow ghost, fast Pac-Man, and long power pellet duration
                return new LevelConfig(1, "Super Easy", 1, 155, 48, 6, 14000, 1);
            case 2:
                // 2 slow ghosts, slightly larger array
                return new LevelConfig(2, "Easy", 2, 148, 62, 7, 11500, 1);
            case 3:
                // 3 ghosts at moderate speed
                return new LevelConfig(3, "Intermediate", 3, 140, 78, 8, 9000, 2);
            default:
                // 4 ghosts, Pac-Man remains faster than them
                return new LevelConfig(4, "Final Challenge", 4, 132, 92, 10, 7000, 2);
        }
    }
}
