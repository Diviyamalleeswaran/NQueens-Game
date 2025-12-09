package concept;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class NQueensAWT extends JFrame {

    private int N;
    private CellButton[][] cells;
    private boolean[][] queens;
    private int queenCount = 0;

    private JLabel timerLabel, movesLabel, statusLabel;
    private JButton resetBtn, autoSolveBtn, hintBtn;
    private Timer secondTimer;       // updates seconds
    private Timer animationTimer;    // updates glow/pulse/pop/brighten/confetti animations
    private int seconds = 0;
    private int moves = 0;

    private boolean gameWon = false;

    // hint state
    private int hintRow = -1, hintCol = -1;
    private int hintTicksRemaining = 0; // animate hint for some ticks

    // brighten state: when a queen is placed, brighten row/col/diags for a few ticks
    private int brightenTicks = 0;
    private int brightenRow = -1, brightenCol = -1;

    // confetti particles for win animation
    private List<ConfettiParticle> confetti = new ArrayList<>();
    private boolean showConfetti = false;

    public NQueensAWT() {
        askBoardSize();
        initGame();
    }

    private void askBoardSize() {
        while (true) {
            String input = JOptionPane.showInputDialog(
                    null,
                    "Enter board size N (4 to 20 recommended):",
                    "Choose board size",
                    JOptionPane.QUESTION_MESSAGE
            );
            if (input == null) System.exit(0);
            try {
                int val = Integer.parseInt(input.trim());
                if (val >= 4 && val <= 20) {
                    N = val;
                    break;
                }
            } catch (Exception ignored) {}
            JOptionPane.showMessageDialog(null, "Please enter a valid integer between 4 and 20.");
        }
        queens = new boolean[N][N];
    }

    private void initGame() {
        setTitle("N-Queens Interactive (Enhanced Animations) - N=" + N);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // top panel: timer, moves, status
        JPanel top = new JPanel(new BorderLayout());
        JPanel labels = new JPanel(new GridLayout(1, 3));
        timerLabel = new JLabel("Time: 0s", SwingConstants.CENTER);
        movesLabel = new JLabel("Moves: 0", SwingConstants.CENTER);
        statusLabel = new JLabel("Place " + N + " non-attacking queens", SwingConstants.CENTER);
        labels.add(timerLabel);
        labels.add(movesLabel);
        labels.add(statusLabel);
        top.add(labels, BorderLayout.CENTER);

        // control buttons
        JPanel controls = new JPanel(new FlowLayout());
        resetBtn = new JButton("Reset");
        autoSolveBtn = new JButton("Auto-Solve");
        hintBtn = new JButton("Hint");
        controls.add(resetBtn);
        controls.add(autoSolveBtn);
        controls.add(hintBtn);
        top.add(controls, BorderLayout.EAST);

        add(top, BorderLayout.NORTH);

        // board (removed confetti drawing from here, moved to JFrame)
        JPanel board = new JPanel(new GridLayout(N, N));
        cells = new CellButton[N][N];

        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                CellButton btn = new CellButton(r, c);
                btn.setFont(new Font("SansSerif", Font.BOLD, Math.max(12, 360 / N)));
                btn.setOpaque(true);
                btn.setBorderPainted(false);
                btn.setBackground(((r + c) % 2 == 0) ? Color.WHITE : Color.LIGHT_GRAY);

                btn.addActionListener(e -> handleCellClick(btn.row, btn.col));
                cells[r][c] = btn;
                board.add(btn);
            }
        }

        add(board, BorderLayout.CENTER);

        // wire up buttons
        resetBtn.addActionListener(e -> resetBoard());
        autoSolveBtn.addActionListener(e -> {
            resetBoard();
            SwingUtilities.invokeLater(() -> {
                autoSolve();
                updateAllHighlights();
            });
        });
        hintBtn.addActionListener(e -> giveHint());

        // timers
        secondTimer = new Timer(1000, e -> {
            seconds++;
            timerLabel.setText("Time: " + seconds + "s");
        });
        secondTimer.start();

        animationTimer = new Timer(40, e -> {
            boolean any = false;
            // tick pulse/pop for all cells
            for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
                CellButton cb = cells[r][c];
                if (cb.pulseTicks > 0) {
                    cb.pulseTicks--;
                    any = true;
                }
                if (cb.popScale < 1.0f && queens[r][c]) {
                    cb.popScale = Math.min(1.0f, cb.popScale + 0.1f);
                    any = true;
                }
            }
            if (brightenTicks > 0) {
                brightenTicks--;
                any = true;
            } else if (brightenRow != -1) {
                brightenRow = -1; brightenCol = -1;
            }
            if (hintTicksRemaining > 0) {
                hintTicksRemaining--;
                any = true;
            } else if (hintRow != -1) {
                hintRow = -1; hintCol = -1;
            }
            // update confetti
            if (showConfetti) {
                for (ConfettiParticle p : confetti) {
                    p.y += p.vy;
                    p.x += p.vx;
                    p.vx += (Math.random() - 0.5) * 0.1; // slight sway
                }
                confetti.removeIf(p -> p.y > getHeight());
                if (confetti.isEmpty()) showConfetti = false;
                any = true;
            }
            if (any) repaint();
        });
        animationTimer.start();

        setSize(Math.min(1000, N * 80 + 200), Math.min(900, N * 80 + 200));
        setLocationRelativeTo(null);
        setVisible(true);

        updateAllHighlights();
    }

    // Override paintComponent to draw confetti on top of everything
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (showConfetti) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (ConfettiParticle p : confetti) {
                g2.setColor(p.color);
                g2.fillOval((int) p.x, (int) p.y, 8, 8);
            }
            g2.dispose();
        }
    }

    private void handleCellClick(int r, int c) {
        if (gameWon) return;

        // if there's a queen, remove it
        if (queens[r][c]) {
            queens[r][c] = false;
            queenCount--;
            moves++;
            movesLabel.setText("Moves: " + moves);
            cells[r][c].pulseTicks = 0; // clear any pulse
            cells[r][c].popScale = 0.0f; // reset pop
            updateAllHighlights();
            return;
        }

        // if already N queens placed, don't allow more
        if (queenCount >= N) {
            JOptionPane.showMessageDialog(this,
                    "Maximum of " + N + " queens already placed.\nRemove one to place another.",
                    "Limit reached", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // check if placing here conflicts with existing queens
        if (!isSafeToPlace(r, c)) {
            JOptionPane.showMessageDialog(this,
                    "⚠ WARNING: Unsafe position! A queen cannot be placed here.",
                    "Unsafe", JOptionPane.WARNING_MESSAGE);
            // show brief red flash on that cell
            cells[r][c].flashUnsafe();
            return; // do not place
        }

        // place queen safely
        queens[r][c] = true;
        queenCount++;
        moves++;
        movesLabel.setText("Moves: " + moves);

        // start pop animation on this cell
        cells[r][c].popScale = 0.0f;

        // start brighten animation for row/col/diags
        brightenRow = r;
        brightenCol = c;
        brightenTicks = 20; // ~800ms

        updateAllHighlights();
        checkWinCondition();
    }

    /** Check if placing a queen at (r,c) would be safe vs current queens */
    private boolean isSafeToPlace(int r, int c) {
        // row & col
        for (int i = 0; i < N; i++) {
            if (queens[r][i]) return false;
            if (queens[i][c]) return false;
        }
        // diagonals
        for (int d = -N; d <= N; d++) {
            int rr = r + d, cc = c + d;
            if (rr >= 0 && rr < N && cc >= 0 && cc < N && queens[rr][cc]) return false;
            rr = r + d; cc = c - d;
            if (rr >= 0 && rr < N && cc >= 0 && cc < N && queens[rr][cc]) return false;
        }
        return true;
    }

    /** Update colors for all cells: queen=yellow, safe=green, unsafe=red, default checkerboard */
    private void updateAllHighlights() {
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            CellButton cb = cells[r][c];
            if (queens[r][c]) {
                cb.baseColor = Color.YELLOW;
            } else if (isSafeToPlace(r, c)) {
                cb.baseColor = ((r + c) % 2 == 0) ? blend(Color.WHITE, new Color(200,255,200), 0.6f) : blend(Color.LIGHT_GRAY, new Color(200,255,200), 0.6f);
            } else {
                cb.baseColor = new Color(255, 150, 150); // red-ish
            }
            cb.setBackground(cb.baseColor);
        }
        repaint();
    }

    /** Blend two colors by ratio (0..1) */
    private Color blend(Color a, Color b, float ratio) {
        ratio = Math.max(0f, Math.min(1f, ratio));
        int r = (int)(a.getRed()*(1-ratio) + b.getRed()*ratio);
        int g = (int)(a.getGreen()*(1-ratio) + b.getGreen()*ratio);
        int bl = (int)(a.getBlue()*(1-ratio) + b.getBlue()*ratio);
        return new Color(r,g,bl);
    }

    /** Auto-solver using backtracking: places one queen per column */
    private boolean autoSolve() {
        // use a fresh board
        queens = new boolean[N][N];
        queenCount = 0;
        moves = 0;
        seconds = 0;
        movesLabel.setText("Moves: 0");
        timerLabel.setText("Time: 0s");
        gameWon = false;

        boolean solved = solveCol(0);
        // animate placed queens
        updateAllHighlights();
        // trigger pop for all queens found
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) if (queens[r][c]) cells[r][c].popScale = 0.0f;
        if (solved) {
            queenCount = N;
            checkWinCondition();
        }
        return solved;
    }

    private boolean solveCol(int col) {
        if (col >= N) return true;
        for (int row = 0; row < N; row++) {
            if (isSafeToPlaceDuringSolve(row, col)) {
                queens[row][col] = true;
                if (solveCol(col + 1)) return true;
                queens[row][col] = false;
            }
        }
        return false;
    }

    // isSafe used during solving must check already placed queens only (same as isSafeToPlace)
    private boolean isSafeToPlaceDuringSolve(int r, int c) {
        for (int i = 0; i < N; i++) {
            if (queens[r][i]) return false;
            if (queens[i][c]) return false;
        }
        for (int d = -N; d <= N; d++) {
            int rr = r + d, cc = c + d;
            if (rr >= 0 && rr < N && cc >= 0 && cc < N && queens[rr][cc]) return false;
            rr = r + d; cc = c - d;
            if (rr >= 0 && rr < N && cc >= 0 && cc < N && queens[rr][cc]) return false;
        }
        return true;
    }

    /** Provide a hint: highlight a safe cell (blue) briefly */
    private void giveHint() {
        if (gameWon) return;
        if (queenCount >= N) {
            JOptionPane.showMessageDialog(this, "Already placed " + N + " queens.");
            return;
        }

        // find any safe cell randomly to be helpful
        java.util.List<int[]> safeCells = new java.util.ArrayList<>();
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            if (!queens[r][c] && isSafeToPlace(r, c)) safeCells.add(new int[]{r,c});
        }

        if (safeCells.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No safe cell available for a hint right now.");
            return;
        }

        Random rnd = new Random();
        int[] pick = safeCells.get(rnd.nextInt(safeCells.size()));
        hintRow = pick[0]; hintCol = pick[1];
        hintTicksRemaining = 25; // ~1 second pulse
        repaint();
    }

    /** Check win: when queenCount == N and there are no conflicts anywhere */
    private void checkWinCondition() {
        if (queenCount != N) return;
        // check any conflict
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            if (queens[r][c]) {
                // temporarily remove self to check conflicts properly
                queens[r][c] = false;
                boolean conflict = !isSafeToPlace(r, c);
                queens[r][c] = true;
                if (conflict) return;
            }
        }
        // no conflicts detected
        gameWon = true;
        secondTimer.stop();
        // start confetti
        startConfetti();
        JOptionPane.showMessageDialog(this,
                "🎉 Congratulations! You placed all " + N + " queens safely!",
                "You Win", JOptionPane.INFORMATION_MESSAGE);
        statusLabel.setText("Solved! Time: " + seconds + "s, Moves: " + moves);
    }

    private void startConfetti() {
        showConfetti = true;
        Random rnd = new Random();
        for (int i = 0; i < 100; i++) { // 100 particles
            confetti.add(new ConfettiParticle(
                    rnd.nextInt(getWidth()), // x
                    -rnd.nextInt(50), // y start above
                    (rnd.nextFloat() - 0.5f) * 2, // vx
                    2 + rnd.nextFloat() * 3, // vy
                    new Color(rnd.nextInt(256), rnd.nextInt(256), rnd.nextInt(256))
            ));
        }
    }

    private void resetBoard() {
        queens = new boolean[N][N];
        queenCount = 0;
        moves = 0;
        seconds = 0;
        gameWon = false;
        hintRow = hintCol = -1;
        hintTicksRemaining = 0;
        brightenRow = brightenCol = -1;
        brightenTicks = 0;
        showConfetti = false;
        confetti.clear();
        for (int r = 0; r < N; r++) for (int c = 0; c < N; c++) {
            cells[r][c].pulseTicks = 0;
            cells[r][c].popScale = 1.0f;
        }
        updateAllHighlights();
        movesLabel.setText("Moves: 0");
        timerLabel.setText("Time: 0s");
        statusLabel.setText("Place " + N + " non-attacking queens");
        secondTimer.restart();
    }

    // --- ConfettiParticle class ---
    private static class ConfettiParticle {
        double x, y, vx, vy;
        Color color;
        ConfettiParticle(double x, double y, double vx, double vy, Color color) {
            this.x = x; this.y = y; this.vx = vx; this.vy = vy; this.color = color;
        }
    }

    // --- CellButton inner class with custom painting for glow/pulse/pop/hint/brighten ---
    private class CellButton extends JButton {
        final int row, col;
        int pulseTicks = 0; // >0 means pulse animation active
        float popScale = 1.0f; // 0..1 for pop animation
                Color baseColor;

                CellButton(int r, int c) {
                    super("");
                    this.row = r; this.col = c;
                    baseColor = ((r + c) % 2 == 0) ? Color.WHITE : Color.LIGHT_GRAY;
                    setBackground(baseColor);
                    setFocusPainted(false);
                }

                // draw glow/pulse/pop/hint/brighten by overriding paintComponent
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    // Draw base background
                    g.setColor(baseColor);
                    g.fillRect(0, 0, getWidth(), getHeight());

                    // Brighten effect for row/col/diags if active
                    if (brightenTicks > 0 && (row == brightenRow || col == brightenCol ||
                        Math.abs(row - brightenRow) == Math.abs(col - brightenCol))) {
                        float bright = brightenTicks / 20f; // 1..0
                        g.setComposite(AlphaComposite.SrcOver.derive(0.3f * bright));
                        g.setColor(Color.WHITE);
                        g.fillRect(0, 0, getWidth(), getHeight());
                        g.setComposite(AlphaComposite.SrcOver);
                    }

                    // If hint active on this cell, draw a blue pulsating ring
                    if (hintRow == row && hintCol == col && hintTicksRemaining > 0) {
                        float progress = (float)hintTicksRemaining / 25f; // 1..0
                        int pad = (int)(Math.max(6, 20 * (1-progress)));
                        Color hintCol = new Color(100, 180, 255, (int)(180 * progress));
                        g.setColor(hintCol);
                        g.setComposite(AlphaComposite.SrcOver.derive(0.9f * progress));
                        g.fillOval(-pad, -pad, getWidth() + pad*2, getHeight() + pad*2);
                    }

                    // If queen present, draw the queen with pop scale
                    if (queens[row][col]) {
                        int size = (int)(Math.min(getWidth(), getHeight()) * popScale) - 14;
                        if (size > 0) {
                            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;

                            // Queen body (chess-like)
                            g.setColor(new Color(200, 40, 40));
                            g.fillOval(x, y, size, size);
                            g.setColor(Color.BLACK);
                            g.setStroke(new BasicStroke(2));
                            g.drawOval(x, y, size, size);
                            
                            

                            // Crown (improved design)
                            g.setColor(Color.YELLOW);
                            int crownHeight = size / 4;
                            int[] crownX = {x + size/2 - crownHeight, x + size/2, x + size/2 + crownHeight, x + size/2 + crownHeight/2, x + size/2 - crownHeight/2};
                            int[] crownY = {y + crownHeight, y, y + crownHeight, y + crownHeight/2, y + crownHeight/2};
                            g.fillPolygon(crownX, crownY, 5);

                            // Add some details like jewels on crown
                            g.setColor(Color.CYAN);
                            g.fillOval(x + size/2 - crownHeight/2, y + crownHeight/4, crownHeight/2, crownHeight/2);
                            g.fillOval(x + size/2 + crownHeight/4, y + crownHeight/4, crownHeight/2, crownHeight/2);
                        }
                    }

                    // pulse glow around placed queens
                    if (pulseTicks > 0) {
                        float p = pulseTicks / 18f; // 1..0
                        int pad = (int)(20 * (1 - p));
                        float alpha = 0.6f * p;
                        Color glow = new Color(255, 215, 60, (int)(200 * p));
                        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
                        g.setColor(glow);
                        g.fillOval(-pad, -pad, getWidth() + pad*2, getHeight() + pad*2);
                    }

                    // draw cell border
                    g.setComposite(AlphaComposite.SrcOver);
                    g.setColor(Color.DARK_GRAY);
                    g.drawRect(0, 0, getWidth()-1, getHeight()-1);

                    g.dispose();
                }

                // flash red briefly if unsafe click attempted
                void flashUnsafe() {
                    final Color orig = baseColor;
                    final Timer flash = new Timer(120, null);
                    final int[] ticks = {0};
                    flash.addActionListener(e -> {
                        ticks[0]++;
                        if (ticks[0] % 2 == 1) setBackground(new Color(255, 100, 100));
                        else setBackground(orig);
                        if (ticks[0] >= 6) {
                            flash.stop();
                            setBackground(orig);
                        }
                    });
                    flash.start();
                }
            }

                // --- main ---
                public static void main(String[] args) {
                    SwingUtilities.invokeLater(NQueensAWT::new);
                }
            }