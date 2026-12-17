package org.example;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.awt.geom.QuadCurve2D;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.Timer;

/**
 * Main game engine: 60 FPS loop, collisions, live algorithm HUD banner
 * with real-time bar chart, algorithm-driven powers, unlockable key, and 4 progressive levels.
 */
public class GamePanel extends JPanel implements ActionListener, KeyListener {
    private enum GameState { START, PLAYING, PAUSED, LEVEL_CLEARED, GAME_OVER, VICTORY }

    private static final int HUD_H = 132;
    private static final int FOOTER_H = 28;
    private static final int BOARD_W = MazeMap.COLUMNS * MazeMap.TILE;
    private static final int BOARD_H = MazeMap.ROWS * MazeMap.TILE;

    private final Timer timer;
    private long lastTickNs;

    private GameState state = GameState.START;
    private int level = 1;
    private int score = 0;
    private LevelConfig config;

    private MazeMap map;
    private Pacman pacman;
    private final List<Ghost> ghosts = new ArrayList<>();
    private final Map<AlgorithmType, AlgorithmRoom> rooms = new LinkedHashMap<>();

    private AlgorithmType activeRoom = AlgorithmType.NONE;
    private boolean keyUnlocked = false;

    private long powerUpUntil = 0;
    private long freezeGhostsUntil = 0;
    private long slowGhostsUntil = 0;
    private long shellPulseUntil = 0;
    private int bubbleStreak = 0;
    private long bubblePulseUntil = 0;
    private long selectionPingUntil = 0;
    private long insertionBoostUntil = 0;
    private int shellPulseGap = 0;

    private String floatingBanner = "";
    private Color floatingBannerColor = Color.WHITE;
    private long floatingBannerUntil = 0;

    private final Random rng = new Random();

    public GamePanel() {
        setPreferredSize(new Dimension(BOARD_W, HUD_H + BOARD_H + FOOTER_H));
        setBackground(new Color(10, 14, 23));
        setFocusable(true);
        addKeyListener(this);

        startLevel(1, true);
        timer = new Timer(16, this);
        lastTickNs = System.nanoTime();
        timer.start();
    }

    private void startLevel(int newLevel, boolean resetScore) {
        this.level = newLevel;
        if (resetScore) {
            score = 0;
        }
        this.config = LevelConfig.get(level);
        this.map = new MazeMap();

        if (pacman == null || resetScore) {
            pacman = new Pacman(13, 10);
            if (resetScore) pacman.resetAll();
        } else {
            pacman.resetPosition();
        }

        // Same base array across all 4 rooms for a fair algorithm comparison
        int[] baseArray = generateRandomArray(config.arraySize);
        rooms.clear();
        rooms.put(AlgorithmType.BUBBLE_SORT,
                new AlgorithmRoom(new BubbleSort(baseArray), 4, 2,
                        map.countPelletsInRoom(AlgorithmType.BUBBLE_SORT)));
        rooms.put(AlgorithmType.SELECTION_SORT,
                new AlgorithmRoom(new SelectionSort(baseArray), 18, 2,
                        map.countPelletsInRoom(AlgorithmType.SELECTION_SORT)));
        rooms.put(AlgorithmType.INSERTION_SORT,
                new AlgorithmRoom(new InsertionSort(baseArray), 4, 13,
                        map.countPelletsInRoom(AlgorithmType.INSERTION_SORT)));
        rooms.put(AlgorithmType.SHELL_SORT,
                new AlgorithmRoom(new ShellSort(baseArray), 18, 13,
                        map.countPelletsInRoom(AlgorithmType.SHELL_SORT)));

        // Ghost spawns placed on open corridors
        int[][] spawns = { {12, 6}, {14, 6}, {2, 8}, {24, 8}, {13, 4} };
        Color[] colors = {
                new Color(239, 83, 80),
                new Color(244, 143, 177),
                new Color(38, 198, 218),
                new Color(255, 167, 38),
                new Color(171, 71, 188)
        };
        ghosts.clear();
        for (int i = 0; i < config.numGhosts; i++) {
            ghosts.add(new Ghost(spawns[i][0], spawns[i][1], colors[i]));
        }

        keyUnlocked = false;
        activeRoom = AlgorithmType.NONE;
        powerUpUntil = 0;
        freezeGhostsUntil = 0;
        slowGhostsUntil = 0;
        shellPulseUntil = 0;
        bubbleStreak = 0;
        bubblePulseUntil = 0;
        selectionPingUntil = 0;
        insertionBoostUntil = 0;
        shellPulseGap = 0;
        showBanner("LEVEL " + level + ": " + config.label.toUpperCase(), Color.YELLOW, 2000);
    }

    private int[] generateRandomArray(int n) {
        Set<Integer> unique = new LinkedHashSet<>();
        while (unique.size() < n) {
            unique.add(10 + rng.nextInt(89));
        }
        int[] arr = new int[n];
        int k = 0;
        for (int val : unique) arr[k++] = val;
        return arr;
    }

    private void showBanner(String text, Color color, long durationMs) {
        floatingBanner = text;
        floatingBannerColor = color;
        floatingBannerUntil = System.currentTimeMillis() + durationMs;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        long nowNs = System.nanoTime();
        double dt = Math.min(0.05, (nowNs - lastTickNs) / 1_000_000_000.0);
        lastTickNs = nowNs;

        if (state == GameState.PLAYING) {
            updateGame(dt);
        }
        repaint();
    }

    private void updateGame(double dt) {
        long now = System.currentTimeMillis();

        // Update active room based on Pac-Man's position
        AlgorithmType newRoom = map.getRoomType(pacman.getRow(), pacman.getCol());
        if (newRoom != activeRoom) {
            activeRoom = newRoom;
        }

        // Pac-Man speed (+30% boost earned from Insertion Sort shifts)
        double pacSpeed = config.pacmanSpeed;
        if (now < insertionBoostUntil) {
            pacSpeed *= 1.30;
        }
        pacman.update(dt, map, pacSpeed);

        // Eat pellet or power pellet
        int row = pacman.getRow();
        int col = pacman.getCol();
        boolean ateSomething = false;
        if (map.hasPellet(row, col)) {
            map.consumePellet(row, col);
            score += 10;
            ateSomething = true;
        } else if (map.hasPowerPellet(row, col)) {
            map.consumePowerPellet(row, col);
            score += 50;
            ateSomething = true;
            powerUpUntil = now + config.powerPelletDurationMs;
            for (Ghost g : ghosts) g.setFrightened(true);
            showBanner("POWER PELLET! Ghosts vulnerable", new Color(100, 181, 246), 1600);
        }

        if (ateSomething) {
            processAlgorithmStep(map.getRoomType(row, col), now);
        }

        // End of power pellet effect
        if (powerUpUntil > 0 && now >= powerUpUntil) {
            powerUpUntil = 0;
            for (Ghost g : ghosts) g.setFrightened(false);
        }

        // Update ghosts applying special effects from Selection and Shell Sort
        double ghostSpeed = config.ghostSpeed;
        if (now < freezeGhostsUntil) {
            ghostSpeed = 0;
        } else if (now < slowGhostsUntil) {
            ghostSpeed *= 0.50;
        }

        for (Ghost g : ghosts) {
            g.update(dt, map, pacman, ghostSpeed);

            double dist = Math.hypot(g.getX() - pacman.getX(), g.getY() - pacman.getY());
            if (dist < MazeMap.TILE * 0.65) {
                if (g.isFrightened() && !g.isEaten()) {
                    g.markEaten();
                    score += 200;
                    showBanner("Ghost eaten! +200", new Color(128, 222, 234), 1000);
                } else if (!g.isEaten() && !pacman.isInvulnerable(now)) {
                    pacman.loseLife(now);
                    if (pacman.getLives() <= 0) {
                        state = GameState.GAME_OVER;
                        return;
                    } else {
                        pacman.resetPosition();
                        for (Ghost other : ghosts) other.reset();
                        showBanner("Caught! Lives left: " + pacman.getLives(), Color.RED, 1800);
                        break;
                    }
                }
            }
        }

        // Check central key pickup
        if (keyUnlocked) {
            double keyX = MazeMap.KEY_COL * MazeMap.TILE;
            double keyY = MazeMap.KEY_ROW * MazeMap.TILE;
            if (Math.hypot(pacman.getX() - keyX, pacman.getY() - keyY) < MazeMap.TILE * 0.75) {
                score += 500;
                if (level < 4) {
                    state = GameState.LEVEL_CLEARED;
                } else {
                    state = GameState.VICTORY;
                }
            }
        }
    }

    private void processAlgorithmStep(AlgorithmType type, long now) {
        AlgorithmRoom room = rooms.get(type);
        if (room == null) return;

        SortingAlgorithm alg = room.getAlgorithm();
        boolean wasCompleted = room.isCompleted();

        // Snapshot algorithm state BEFORE executing this pellet's step(s)
        int prevComps = alg.getComparisons();
        int prevMin = (alg instanceof SelectionSort) ? ((SelectionSort) alg).getMinIdx() : -1;
        int prevSorted = (alg instanceof SelectionSort) ? ((SelectionSort) alg).getSortedLimit() : -1;
        boolean prevWasInserting = (alg instanceof InsertionSort) && ((InsertionSort) alg).isInserting();
        int prevKey = (alg instanceof InsertionSort) ? ((InsertionSort) alg).getKey() : -1;
        int prevInsSorted = (alg instanceof InsertionSort) ? ((InsertionSort) alg).getSortedLimit() : -1;
        int prevGap = (alg instanceof ShellSort) ? ((ShellSort) alg).getGap() : 0;

        int swapsDone = room.recordPelletEaten(config.stepsPerPellet);

        // Distinctive gameplay powers driven directly by each algorithm's real step
        if (type == AlgorithmType.BUBBLE_SORT) {
            if (swapsDone > 0) {
                bubbleStreak = Math.min(5, bubbleStreak + 1);
                int bonus = bubbleStreak * 5;
                score += bonus;
                bubblePulseUntil = now + 450;
                showBanner("BUBBLE SWAP x" + bubbleStreak + "! +" + bonus + " pts",
                        type.borderColor, 900);
            } else if (!wasCompleted && alg.getComparisons() > prevComps) {
                bubbleStreak = 0;
            }
        } else if (type == AlgorithmType.SELECTION_SORT) {
            SelectionSort sel = (SelectionSort) alg;
            if (swapsDone > 0) {
                freezeGhostsUntil = now + 650;
                showBanner("SELECTION MIN PLACED! Ghosts frozen 0.65s",
                        type.borderColor, 1100);
            } else if (!sel.isCompleted() && sel.getSortedLimit() == prevSorted
                    && sel.getComparisons() > prevComps && sel.getMinIdx() != prevMin) {
                score += 5;
                selectionPingUntil = now + 450;
                showBanner("NEW MIN FOUND: " + sel.getArray()[sel.getMinIdx()] + " (+5)",
                        new Color(255, 238, 88), 900);
            }
        } else if (type == AlgorithmType.INSERTION_SORT) {
            InsertionSort ins = (InsertionSort) alg;
            if (swapsDone > 0) {
                insertionBoostUntil = now + 1800;
                showBanner("INSERTION SHIFT! Speed +30% (1.8s)",
                        type.borderColor, 1100);
            } else if (!wasCompleted && ins.getSortedLimit() > prevInsSorted) {
                int placedKey = prevWasInserting ? prevKey : ins.getKey();
                score += 15;
                showBanner("KEY " + placedKey + " INSERTED! +15 pts",
                        new Color(129, 230, 134), 1000);
            }
        } else if (type == AlgorithmType.SHELL_SORT) {
            ShellSort shell = (ShellSort) alg;
            int newGap = shell.getGap();
            if (swapsDone > 0 && prevGap > 1) {
                shellPulseGap = (newGap > 1) ? newGap : prevGap;
                slowGhostsUntil = now + 900;
                shellPulseUntil = now + 550;
                showBanner("SHELL WAVE (Gap " + shellPulseGap + ")! Ghosts slowed",
                        type.borderColor, 1100);
            } else if (!shell.isCompleted() && newGap < prevGap && newGap > 0) {
                score += 30;
                showBanner("GAP SHRUNK: " + prevGap + " -> " + newGap + " (+30 pts)",
                        new Color(224, 150, 255), 1100);
            }
        }

        if (!wasCompleted && room.isCompleted()) {
            score += 250;
            showBanner(type.shortName + " SORTED! +250", type.borderColor, 1800);

            if (allRoomsCompleted() && !keyUnlocked) {
                keyUnlocked = true;
                showBanner("KEY UNLOCKED IN THE CENTER!", new Color(255, 215, 0), 2800);
            }
        }
    }

    private boolean allRoomsCompleted() {
        for (AlgorithmRoom r : rooms.values()) {
            if (!r.isCompleted()) return false;
        }
        return true;
    }

    private int countCompletedRooms() {
        int total = 0;
        for (AlgorithmRoom r : rooms.values()) {
            if (r.isCompleted()) total++;
        }
        return total;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        long now = System.currentTimeMillis();
        drawHUDAndBanner(g2, now);
        drawMaze(g2, now);
        drawMiniVisualizers(g2);
        drawKey(g2, now);
        drawPacman(g2, now);
        drawGhosts(g2, now);
        drawFooter(g2);

        if (now < floatingBannerUntil && state == GameState.PLAYING) {
            drawFloatingBanner(g2);
        }

        if (state != GameState.PLAYING) {
            drawStateOverlay(g2);
        }

        Toolkit.getDefaultToolkit().sync();
    }

    private void drawHUDAndBanner(Graphics2D g2, long now) {
        // Top status bar
        g2.setColor(new Color(14, 19, 30));
        g2.fillRect(0, 0, BOARD_W, 30);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.setColor(Color.WHITE);
        g2.drawString("LEVEL: " + level + "/4 (" + config.label + ")", 14, 20);
        g2.drawString("SCORE: " + String.format("%05d", score), 260, 20);
        g2.drawString("ROOMS: " + countCompletedRooms() + "/4", 415, 20);

        g2.setColor(keyUnlocked ? new Color(255, 215, 0) : new Color(160, 175, 190));
        g2.drawString(keyUnlocked ? "KEY: IN THE CENTER!" : "KEY: Locked", 545, 20);

        // Lives drawn as mini Pac-Man icons
        g2.setColor(Color.WHITE);
        g2.drawString("LIVES:", 725, 20);
        g2.setColor(new Color(255, 235, 59));
        for (int i = 0; i < pacman.getLives(); i++) {
            g2.fill(new Arc2D.Double(778 + i * 24, 7, 16, 16, 35, 290, Arc2D.PIE));
        }

        // Active Algorithm HUD card
        AlgorithmType type = activeRoom;
        g2.setColor(type.backgroundColor);
        g2.fillRect(8, 34, BOARD_W - 16, 92);
        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(type.borderColor);
        g2.drawRoundRect(8, 34, BOARD_W - 16, 92, 10, 10);

        AlgorithmRoom room = rooms.get(type);
        g2.setColor(type.borderColor);
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        g2.drawString("ALGORITHM: " + type.name, 20, 56);

        g2.setColor(new Color(235, 240, 248));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString(type.description, 20, 74);

        g2.setColor(new Color(200, 225, 245));
        g2.drawString(type.gameEffect, 20, 91);

        if (room != null) {
            SortingAlgorithm alg = room.getAlgorithm();
            g2.setColor(new Color(255, 235, 130));
            g2.setFont(new Font("Monospaced", Font.BOLD, 12));
            String extra = "";
            if (alg instanceof ShellSort) {
                extra = " | Gap: " + ((ShellSort) alg).getGap();
            } else if (alg instanceof InsertionSort && ((InsertionSort) alg).isInserting()) {
                extra = " | Key: " + ((InsertionSort) alg).getKey();
            } else if (alg instanceof SelectionSort && !alg.isCompleted()) {
                extra = " | MinIdx: " + ((SelectionSort) alg).getMinIdx();
            }
            g2.drawString("Comp: " + alg.getComparisons() + " | Swaps: " + alg.getSwaps()
                    + " | " + type.complexity + extra, 20, 110);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.ITALIC, 11));
            g2.drawString("Step: " + alg.getStatusMessage(), 20, 123);

            // Large live bar chart for the active room
            drawBarChart(g2, alg, 470, 42, BOARD_W - 492, 76, true);
        } else {
            g2.setColor(new Color(220, 228, 235));
            g2.setFont(new Font("SansSerif", Font.BOLD, 13));
            g2.drawString("Enter any of the 4 rooms to watch its algorithm live.", 470, 82);
        }
    }

    private void drawBarChart(Graphics2D g2, SortingAlgorithm alg,
                              int x, int y, int w, int h, boolean detailed) {
        int[] arr = alg.getArray();
        int n = arr.length;
        if (n == 0) return;

        int maxVal = 1;
        for (int v : arr) if (v > maxVal) maxVal = v;

        double barWidth = (double) (w - 8) / n;
        int baseY = y + h - (detailed ? 14 : 2);
        int maxH = h - (detailed ? 26 : 6);

        for (int k = 0; k < n; k++) {
            int bh = Math.max(4, (int) ((arr[k] / (double) maxVal) * maxH));
            int bx = x + 4 + (int) Math.round(k * barWidth);
            int bw = Math.max(3, (int) Math.round(barWidth) - (detailed ? 4 : 2));
            int by = baseY - bh;

            Color c = alg.getType().borderColor;
            if (alg.isCompleted()) {
                c = new Color(102, 187, 106);
            } else if (k == alg.getIndexA() || k == alg.getIndexB()) {
                c = new Color(255, 82, 82);
            } else if (alg instanceof SelectionSort && k == ((SelectionSort) alg).getMinIdx()) {
                c = new Color(255, 238, 88);
            } else if (alg instanceof BubbleSort && k >= ((BubbleSort) alg).getSortedStart()) {
                c = new Color(76, 175, 80);
            } else if (alg instanceof SelectionSort && k < ((SelectionSort) alg).getSortedLimit()) {
                c = new Color(76, 175, 80);
            } else if (alg instanceof InsertionSort && k < ((InsertionSort) alg).getSortedLimit()) {
                c = new Color(76, 175, 80);
            }

            // Visual lift effect for the key being inserted in Insertion Sort
            if (detailed && alg instanceof InsertionSort && ((InsertionSort) alg).isInserting()
                    && k == alg.getIndexB()) {
                by -= 4;
            }

            g2.setColor(c);
            g2.fillRoundRect(bx, by, bw, bh, 3, 3);

            if (detailed) {
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Monospaced", Font.BOLD, 10));
                String txt = String.valueOf(arr[k]);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(txt, bx + (bw - fm.stringWidth(txt)) / 2, baseY + 11);

                // Yellow minimum pointer triangle for Selection Sort
                if (!alg.isCompleted() && alg instanceof SelectionSort
                        && k == ((SelectionSort) alg).getMinIdx()) {
                    g2.setColor(new Color(255, 238, 88));
                    int mx = bx + bw / 2;
                    g2.fillPolygon(new int[]{mx - 4, mx + 4, mx}, new int[]{by - 7, by - 7, by - 1}, 3);
                }
            }
        }

        // Curved arc visualizing the gap jump in Shell Sort
        if (detailed && !alg.isCompleted() && alg instanceof ShellSort) {
            int a = alg.getIndexA();
            int b = alg.getIndexB();
            if (a >= 0 && b >= 0 && a != b) {
                double x1 = x + 4 + a * barWidth + barWidth / 2.0 - 2;
                double x2 = x + 4 + b * barWidth + barWidth / 2.0 - 2;
                g2.setStroke(new BasicStroke(2f));
                g2.setColor(new Color(224, 150, 255));
                QuadCurve2D arc = new QuadCurve2D.Double(x1, y + 12, (x1 + x2) / 2.0, y - 6, x2, y + 12);
                g2.draw(arc);
            }
        }
    }

    private void drawMaze(Graphics2D g2, long now) {
        int tile = MazeMap.TILE;
        double pulse = 0.75 + 0.25 * Math.sin(now / 180.0);

        for (int r = 0; r < MazeMap.ROWS; r++) {
            for (int c = 0; c < MazeMap.COLUMNS; c++) {
                int px = c * tile;
                int py = HUD_H + r * tile;
                AlgorithmType type = map.getRoomType(r, c);

                // Subtle floor tint per room
                if (!map.isWall(r, c)) {
                    g2.setColor(type == AlgorithmType.NONE
                            ? new Color(14, 18, 28)
                            : new Color(type.backgroundColor.getRed(), type.backgroundColor.getGreen(),
                            type.backgroundColor.getBlue(), 105));
                    g2.fillRect(px, py, tile, tile);
                }

                if (map.isWall(r, c)) {
                    if (map.isVisualizerBox(r, c)) continue;
                    g2.setColor(type == AlgorithmType.NONE
                            ? new Color(46, 58, 74)
                            : type.borderColor.darker().darker());
                    g2.fillRect(px + 2, py + 2, tile - 4, tile - 4);
                    g2.setStroke(new BasicStroke(1.5f));
                    g2.setColor(type == AlgorithmType.NONE
                            ? new Color(100, 120, 140)
                            : type.borderColor);
                    g2.drawRoundRect(px + 3, py + 3, tile - 6, tile - 6, 5, 5);
                } else if (map.hasPellet(r, c)) {
                    g2.setColor(new Color(255, 243, 200));
                    g2.fillOval(px + tile / 2 - 3, py + tile / 2 - 3, 6, 6);
                } else if (map.hasPowerPellet(r, c)) {
                    int rad = (int) (7 + 2 * pulse);
                    g2.setColor(Color.WHITE);
                    g2.fillOval(px + tile / 2 - rad, py + tile / 2 - rad, rad * 2, rad * 2);
                }
            }
        }
    }

    private void drawMiniVisualizers(Graphics2D g2) {
        int tile = MazeMap.TILE;
        for (AlgorithmRoom room : rooms.values()) {
            int x = room.getBoxStartCol() * tile + 2;
            int y = HUD_H + room.getBoxStartRow() * tile + 2;
            int w = 5 * tile - 4;
            int h = 2 * tile - 4;

            AlgorithmType type = room.getType();
            g2.setColor(new Color(12, 16, 24, 240));
            g2.fillRoundRect(x, y, w, h, 8, 8);
            g2.setStroke(new BasicStroke(2f));
            g2.setColor(room.isCompleted() ? new Color(102, 187, 106) : type.borderColor);
            g2.drawRoundRect(x, y, w, h, 8, 8);

            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.setColor(room.isCompleted() ? new Color(129, 230, 134) : type.borderColor);
            String statusText = room.isCompleted()
                    ? type.shortName + " [DONE]"
                    : type.shortName + " (" + room.getEatenPellets() + "/" + room.getTotalPellets() + ")";
            g2.drawString(statusText, x + 7, y + 13);

            drawBarChart(g2, room.getAlgorithm(), x + 4, y + 17, w - 8, h - 20, false);
        }
    }

    private void drawKey(Graphics2D g2, long now) {
        int cx = MazeMap.KEY_COL * MazeMap.TILE + MazeMap.TILE / 2;
        int cy = HUD_H + MazeMap.KEY_ROW * MazeMap.TILE + MazeMap.TILE / 2;

        if (!keyUnlocked) {
            g2.setColor(new Color(120, 130, 145, 110));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval(cx - 10, cy - 10, 20, 20);
            g2.drawRect(cx - 5, cy - 2, 10, 8);
            return;
        }

        // Pulsing golden halo once the key is unlocked
        double r = 15 + 5 * Math.sin(now / 160.0);
        g2.setColor(new Color(255, 215, 0, 90));
        g2.fillOval((int) (cx - r), (int) (cy - r), (int) (r * 2), (int) (r * 2));

        g2.setColor(new Color(255, 215, 0));
        g2.setStroke(new BasicStroke(3f));
        g2.drawOval(cx - 10, cy - 6, 10, 10);
        g2.drawLine(cx, cy - 1, cx + 11, cy - 1);
        g2.drawLine(cx + 6, cy - 1, cx + 6, cy + 5);
        g2.drawLine(cx + 10, cy - 1, cx + 10, cy + 5);
    }

    private void drawPacman(Graphics2D g2, long now) {
        if (pacman.isInvulnerable(now) && (now / 110) % 2 == 0) return;

        int px = (int) Math.round(pacman.getX());
        int py = HUD_H + (int) Math.round(pacman.getY());
        int tile = MazeMap.TILE;

        // Cyan bubble pop (Bubble Sort swap)
        if (now < bubblePulseUntil) {
            double prog = 1.0 - (bubblePulseUntil - now) / 450.0;
            int rad = (int) (16 + prog * 28);
            g2.setColor(new Color(0, 188, 212, (int) ((1.0 - prog) * 185)));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(px + tile / 2 - rad, py + tile / 2 - rad, rad * 2, rad * 2);
        }

        // Amber radar ping (Selection Sort new minimum found)
        if (now < selectionPingUntil) {
            double prog = 1.0 - (selectionPingUntil - now) / 450.0;
            int rad = (int) (14 + prog * 34);
            g2.setColor(new Color(255, 238, 88, (int) ((1.0 - prog) * 200)));
            g2.setStroke(new BasicStroke(2f));
            g2.drawOval(px + tile / 2 - rad, py + tile / 2 - rad, rad * 2, rad * 2);
        }

        // Green speed aura (Insertion Sort earned speed boost)
        if (now < insertionBoostUntil) {
            double pulse = 0.5 + 0.5 * Math.sin(now / 70.0);
            int rad = (int) (19 + pulse * 5);
            g2.setColor(new Color(0, 230, 118, 175));
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawOval(px + tile / 2 - rad, py + tile / 2 - rad, rad * 2, rad * 2);
        }

        // Purple pulse wave (Shell Sort gap > 1 shift; radius scales with gap)
        if (now < shellPulseUntil) {
            double prog = 1.0 - (shellPulseUntil - now) / 550.0;
            int maxExpand = 22 + shellPulseGap * 16;
            int rad = (int) (18 + prog * maxExpand);
            g2.setColor(new Color(206, 147, 216, (int) ((1.0 - prog) * 195)));
            g2.setStroke(new BasicStroke(3f));
            g2.drawOval(px + tile / 2 - rad, py + tile / 2 - rad, rad * 2, rad * 2);
        }

        double rot = 0;
        switch (pacman.getCurrentDirection()) {
            case RIGHT: rot = 0; break;
            case UP:    rot = 90; break;
            case LEFT:  rot = 180; break;
            case DOWN:  rot = 270; break;
            default:    rot = 0; break;
        }
        double mouth = pacman.getMouthAngle();
        g2.setColor(new Color(255, 235, 59));
        g2.fill(new Arc2D.Double(px + 3, py + 3, tile - 6, tile - 6,
                rot + mouth, 360 - 2 * mouth, Arc2D.PIE));
    }

    private void drawGhosts(Graphics2D g2, long now) {
        int tile = MazeMap.TILE;
        long powerRemaining = powerUpUntil - now;

        for (Ghost g : ghosts) {
            int px = (int) Math.round(g.getX()) + 4;
            int py = HUD_H + (int) Math.round(g.getY()) + 3;
            int w = tile - 8;
            int h = tile - 6;

            if (!g.isEaten()) {
                Color body = g.getColor();
                if (g.isFrightened()) {
                    boolean blink = powerRemaining < 2000 && (now / 140) % 2 == 0;
                    body = blink ? Color.WHITE : new Color(41, 98, 255);
                }
                g2.setColor(body);
                g2.fillArc(px, py, w, w, 0, 180);
                g2.fillRect(px, py + w / 2, w, h - w / 2 - 4);
                // Bottom wavy skirt
                for (int i = 0; i < 3; i++) {
                    g2.fillOval(px + i * (w / 3), py + h - 8, w / 3 + 1, 8);
                }
            }

            // Eyes
            g2.setColor(Color.WHITE);
            g2.fillOval(px + 5, py + 7, 6, 7);
            g2.fillOval(px + w - 11, py + 7, 6, 7);
            g2.setColor(new Color(20, 40, 120));
            int ox = g.getDirection().dx * 2;
            int oy = g.getDirection().dy * 2;
            g2.fillOval(px + 7 + ox, py + 9 + oy, 3, 3);
            g2.fillOval(px + w - 9 + ox, py + 9 + oy, 3, 3);

            // Highlight outline while frozen by Selection Sort
            if (now < freezeGhostsUntil && !g.isEaten()) {
                g2.setColor(new Color(255, 224, 130, 170));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(px - 2, py - 2, w + 4, h + 4);
            }
        }
    }

    private void drawFooter(Graphics2D g2) {
        int y = HUD_H + BOARD_H;
        g2.setColor(new Color(14, 19, 30));
        g2.fillRect(0, y, BOARD_W, FOOTER_H);
        g2.setColor(new Color(175, 190, 210));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString("Arrows / WASD: Move   |   P: Pause   |   R: Restart level   |   "
                + "Goal: Sort all 4 rooms and grab the golden key in the center", 18, y + 18);
    }

    private void drawFloatingBanner(Graphics2D g2) {
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(floatingBanner) + 28;
        int bx = (BOARD_W - tw) / 2;
        int by = HUD_H + 14;
        g2.setColor(new Color(10, 14, 24, 220));
        g2.fillRoundRect(bx, by, tw, 30, 10, 10);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(floatingBannerColor);
        g2.drawRoundRect(bx, by, tw, 30, 10, 10);
        g2.drawString(floatingBanner, bx + 14, by + 21);
    }

    private void drawStateOverlay(Graphics2D g2) {
        g2.setColor(new Color(5, 8, 15, 200));
        g2.fillRect(0, HUD_H, BOARD_W, BOARD_H);

        String title = "";
        String subtitle = "";
        String action = "";
        Color titleColor = Color.YELLOW;

        switch (state) {
            case START:
                title = "ALGO-PAC: THE 4 ALGORITHMS";
                subtitle = "Each room runs Bubble, Selection, Insertion, or Shell Sort in real time.";
                action = "Press ENTER or SPACE to start Level 1";
                titleColor = new Color(255, 235, 59);
                break;
            case PAUSED:
                title = "PAUSED";
                subtitle = "Level " + level + " - Rooms sorted: " + countCompletedRooms() + "/4";
                action = "Press P or SPACE to resume";
                titleColor = new Color(128, 222, 234);
                break;
            case LEVEL_CLEARED:
                title = "LEVEL " + level + " CLEARED!";
                subtitle = "You grabbed the key! Next level adds more ghosts, larger arrays, and faster foes.";
                action = "Press ENTER or SPACE to start Level " + (level + 1);
                titleColor = new Color(102, 187, 106);
                break;
            case GAME_OVER:
                title = "GAME OVER";
                subtitle = "Final score: " + score + " pts (Level " + level + ")";
                action = "Press ENTER or SPACE to play again from Level 1";
                titleColor = new Color(239, 83, 80);
                break;
            case VICTORY:
                title = "TOTAL VICTORY! ALL 4 LEVELS CLEARED";
                subtitle = "You mastered Bubble, Selection, Insertion, and Shell Sort. Score: " + score;
                action = "Press ENTER or SPACE to play again";
                titleColor = new Color(255, 215, 0);
                break;
            default:
                break;
        }

        int cy = HUD_H + BOARD_H / 2 - 20;
        g2.setFont(new Font("SansSerif", Font.BOLD, 30));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(titleColor);
        g2.drawString(title, (BOARD_W - fm.stringWidth(title)) / 2, cy);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
        fm = g2.getFontMetrics();
        g2.setColor(Color.WHITE);
        g2.drawString(subtitle, (BOARD_W - fm.stringWidth(subtitle)) / 2, cy + 38);

        g2.setFont(new Font("SansSerif", Font.BOLD, 15));
        fm = g2.getFontMetrics();
        g2.setColor(new Color(255, 235, 130));
        g2.drawString(action, (BOARD_W - fm.stringWidth(action)) / 2, cy + 80);
    }

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        if (state == GameState.START) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                state = GameState.PLAYING;
            }
            return;
        }

        if (state == GameState.LEVEL_CLEARED) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                startLevel(level + 1, false);
                state = GameState.PLAYING;
            }
            return;
        }

        if (state == GameState.GAME_OVER || state == GameState.VICTORY) {
            if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
                startLevel(1, true);
                state = GameState.PLAYING;
            }
            return;
        }

        if (code == KeyEvent.VK_P) {
            state = (state == GameState.PAUSED) ? GameState.PLAYING : GameState.PAUSED;
            return;
        }

        if (state == GameState.PAUSED && code == KeyEvent.VK_SPACE) {
            state = GameState.PLAYING;
            return;
        }

        if (code == KeyEvent.VK_R) {
            startLevel(level, false);
            pacman.resetAll();
            state = GameState.PLAYING;
            return;
        }

        if (state == GameState.PLAYING) {
            if (code == KeyEvent.VK_UP || code == KeyEvent.VK_W) {
                pacman.requestDirection(Direction.UP);
            } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_S) {
                pacman.requestDirection(Direction.DOWN);
            } else if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
                pacman.requestDirection(Direction.LEFT);
            } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
                pacman.requestDirection(Direction.RIGHT);
            }
        }
    }

    @Override public void keyReleased(KeyEvent e) {}
    @Override public void keyTyped(KeyEvent e) {}
}