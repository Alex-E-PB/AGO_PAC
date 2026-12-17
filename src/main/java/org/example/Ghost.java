package org.example;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Ghost entity with normal, frightened (edible), and eaten (returning home) states.
 * Slightly adapts its patrol behavior based on the current algorithm room.
 */
public class Ghost {
    private static final Random RNG = new Random();

    private final double startX;
    private final double startY;
    private final Color color;
    private double x;
    private double y;
    private Direction dir = Direction.LEFT;
    private boolean frightened = false;
    private boolean eaten = false;
    private int lastDecisionRow = -1;
    private int lastDecisionCol = -1;

    public Ghost(int startCol, int startRow, Color color) {
        this.startX = startCol * MazeMap.TILE;
        this.startY = startRow * MazeMap.TILE;
        this.color = color;
        reset();
    }

    public void reset() {
        this.x = startX;
        this.y = startY;
        this.dir = RNG.nextBoolean() ? Direction.LEFT : Direction.RIGHT;
        this.frightened = false;
        this.eaten = false;
        this.lastDecisionRow = -1;
        this.lastDecisionCol = -1;
    }

    public void update(double dt, MazeMap map, Pacman pacman, double baseSpeed) {
        int tile = MazeMap.TILE;
        double speed = baseSpeed;
        if (eaten) speed *= 1.65;
        else if (frightened) speed *= 0.62;

        double step = speed * dt;
        int row = getRow();
        int col = getCol();

        double tol = Math.max(3.5, step * 0.9);
        boolean centered = Math.abs(x - col * tile) <= tol && Math.abs(y - row * tile) <= tol;

        if (centered && (row != lastDecisionRow || col != lastDecisionCol)) {
            x = col * tile;
            y = row * tile;
            dir = chooseDirection(map, pacman, row, col);
            lastDecisionRow = row;
            lastDecisionCol = col;
        }

        double nx = x + dir.dx * step;
        double ny = y + dir.dy * step;
        boolean blocked = false;

        if (dir == Direction.RIGHT && map.isWall(row, (int) Math.floor((nx + tile - 1) / tile))) {
            x = col * tile;
            blocked = true;
        } else if (dir == Direction.LEFT && map.isWall(row, (int) Math.floor(nx / tile))) {
            x = col * tile;
            blocked = true;
        } else if (dir == Direction.DOWN && map.isWall((int) Math.floor((ny + tile - 1) / tile), col)) {
            y = row * tile;
            blocked = true;
        } else if (dir == Direction.UP && map.isWall((int) Math.floor(ny / tile), col)) {
            y = row * tile;
            blocked = true;
        } else {
            x = nx;
            y = ny;
        }

        if (blocked) {
            lastDecisionRow = -1;
            lastDecisionCol = -1;
            dir = chooseDirection(map, pacman, row, col);
        }

        // Side warp tunnel
        double maxX = (MazeMap.COLUMNS - 1) * tile;
        if (x < -tile / 2.0) {
            x = maxX + tile / 2.0 - 1;
            lastDecisionCol = -1;
        } else if (x > maxX + tile / 2.0) {
            x = -tile / 2.0 + 1;
            lastDecisionCol = -1;
        }

        // Respawn upon reaching home coordinates
        if (eaten && Math.hypot(x - startX, y - startY) < tile * 0.65) {
            eaten = false;
            frightened = false;
        }
    }

    private Direction chooseDirection(MazeMap map, Pacman pacman, int row, int col) {
        List<Direction> candidates = new ArrayList<>();
        Direction[] all = { Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT };

        for (Direction d : all) {
            if (!d.isOpposite(dir) && map.isWalkable(row + d.dy, col + d.dx)) {
                candidates.add(d);
            }
        }
        if (candidates.isEmpty()) {
            for (Direction d : all) {
                if (map.isWalkable(row + d.dy, col + d.dx)) {
                    candidates.add(d);
                }
            }
        }
        if (candidates.isEmpty()) return dir.opposite();

        // Target depends on current state
        double targetX = eaten ? startX : pacman.getX();
        double targetY = eaten ? startY : pacman.getY();
        AlgorithmType room = map.getRoomType(row, col);

        // Inside Bubble Sort room, favor horizontal sweeps when possible
        if (!eaten && !frightened && room == AlgorithmType.BUBBLE_SORT && RNG.nextDouble() < 0.35) {
            List<Direction> horizontals = new ArrayList<>();
            for (Direction d : candidates) {
                if (d == Direction.LEFT || d == Direction.RIGHT) horizontals.add(d);
            }
            if (!horizontals.isEmpty()) {
                return horizontals.get(RNG.nextInt(horizontals.size()));
            }
        }

        // Random chance so ghosts don't stack on the exact same path
        double randomChance = (room == AlgorithmType.SELECTION_SORT) ? 0.10 : 0.25;
        if (!eaten && RNG.nextDouble() < randomChance) {
            return candidates.get(RNG.nextInt(candidates.size()));
        }

        Direction best = candidates.get(0);
        double bestDist = frightened ? -1 : Double.MAX_VALUE;

        for (Direction d : candidates) {
            double px = (col + d.dx) * MazeMap.TILE;
            double py = (row + d.dy) * MazeMap.TILE;
            double dist = Math.hypot(px - targetX, py - targetY);
            if (frightened && !eaten) {
                if (dist > bestDist) { bestDist = dist; best = d; }
            } else {
                if (dist < bestDist) { bestDist = dist; best = d; }
            }
        }
        return best;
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
    public Color getColor() { return color; }
    public Direction getDirection() { return dir; }
    public boolean isFrightened() { return frightened; }
    public boolean isEaten() { return eaten; }
    public void setFrightened(boolean frightened) { if (!eaten) this.frightened = frightened; }
    public void markEaten() { this.eaten = true; this.frightened = false; }
}