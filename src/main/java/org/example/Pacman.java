package org.example;

/**
 * Pac-Man entity with grid-aligned turning, mouth animation, warp tunnel, and lives.
 */
public class Pacman {
    private final double startX;
    private final double startY;
    private double x;
    private double y;
    private Direction currentDir = Direction.LEFT;
    private Direction desiredDir = Direction.LEFT;
    private int lives = 3;
    private long invulnerableUntil = 0;
    private double mouthTime = 0;

    public Pacman(int startCol, int startRow) {
        this.startX = startCol * MazeMap.TILE;
        this.startY = startRow * MazeMap.TILE;
        resetPosition();
    }

    public void resetPosition() {
        this.x = startX;
        this.y = startY;
        this.currentDir = Direction.LEFT;
        this.desiredDir = Direction.LEFT;
    }

    public void resetAll() {
        lives = 3;
        invulnerableUntil = 0;
        resetPosition();
    }

    public void requestDirection(Direction dir) {
        this.desiredDir = dir;
    }

    public void update(double dt, MazeMap map, double speed) {
        int tile = MazeMap.TILE;
        double step = speed * dt;
        mouthTime += dt * 11.0;

        int row = getRow();
        int col = getCol();

        // Instant reverse when turning in the opposite direction
        if (desiredDir != Direction.NONE && desiredDir.isOpposite(currentDir)) {
            currentDir = desiredDir;
        } else if (desiredDir != Direction.NONE && desiredDir != currentDir) {
            double tol = Math.max(4.5, step * 0.85);
            boolean centeredX = Math.abs(x - col * tile) <= tol;
            boolean centeredY = Math.abs(y - row * tile) <= tol;
            if (centeredX && centeredY && map.isWalkable(row + desiredDir.dy, col + desiredDir.dx)) {
                x = col * tile;
                y = row * tile;
                currentDir = desiredDir;
            }
        }

        // Advance in the current direction without crossing walls
        double nx = x + currentDir.dx * step;
        double ny = y + currentDir.dy * step;

        if (currentDir == Direction.RIGHT) {
            int nextCol = (int) Math.floor((nx + tile - 1) / tile);
            if (map.isWall(row, nextCol)) {
                x = col * tile;
            } else {
                x = nx;
            }
        } else if (currentDir == Direction.LEFT) {
            int nextCol = (int) Math.floor(nx / tile);
            if (map.isWall(row, nextCol)) {
                x = col * tile;
            } else {
                x = nx;
            }
        } else if (currentDir == Direction.DOWN) {
            int nextRow = (int) Math.floor((ny + tile - 1) / tile);
            if (map.isWall(nextRow, col)) {
                y = row * tile;
            } else {
                y = ny;
            }
        } else if (currentDir == Direction.UP) {
            int nextRow = (int) Math.floor(ny / tile);
            if (map.isWall(nextRow, col)) {
                y = row * tile;
            } else {
                y = ny;
            }
        }

        // Side warp tunnel
        double maxX = (MazeMap.COLUMNS - 1) * tile;
        if (x < -tile / 2.0) {
            x = maxX + tile / 2.0 - 1;
        } else if (x > maxX + tile / 2.0) {
            x = -tile / 2.0 + 1;
        }
    }

    public int getRow() {
        return Math.max(0, Math.min(MazeMap.ROWS - 1,
                (int) Math.floor((y + MazeMap.TILE / 2.0) / MazeMap.TILE)));
    }

    public int getCol() {
        return Math.max(0, Math.min(MazeMap.COLUMNS - 1,
                (int) Math.floor((x + MazeMap.TILE / 2.0) / MazeMap.TILE)));
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public Direction getCurrentDirection() { return currentDir; }
    public int getLives() { return lives; }
    public void loseLife(long nowMs) {
        lives = Math.max(0, lives - 1);
        invulnerableUntil = nowMs + 2200;
    }
    public boolean isInvulnerable(long nowMs) { return nowMs < invulnerableUntil; }
    public double getMouthAngle() { return 12 + 30 * Math.abs(Math.sin(mouthTime)); }
}
