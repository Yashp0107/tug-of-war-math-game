import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Random;

public class TugOfWarMathGame extends JFrame {

    // ===== Game config =====
    private static final int WIN_DISTANCE = 10;
    private static final int MOVE_STEP = 1;

    // ===== Game state =====
    private int ropePosition = 0; // -WIN_DISTANCE .. +WIN_DISTANCE

    private int scoreLeft = 0;    // Left player (TOP ROW)  <-- swapped
    private int scoreRight = 0;   // Right player (NUMPAD)  <-- swapped

    private final Random random = new Random();

    // Each player has own question and answer
    // Requirement: do NOT change question unless that player answers correctly.
    private Question leftQ;
    private Question rightQ;

    // typed buffers (no textfields)
    private final StringBuilder leftBuf = new StringBuilder();   // LEFT uses TOP ROW digits
    private final StringBuilder rightBuf = new StringBuilder();  // RIGHT uses NUMPAD digits

    // ===== UI =====
    private final JLabel leftTitle = new JLabel("LEFT PLAYER (TOP ROW)", SwingConstants.CENTER);
    private final JLabel rightTitle = new JLabel("RIGHT PLAYER (NUMPAD)", SwingConstants.CENTER);

    private final JLabel questionLeft = new JLabel("", SwingConstants.CENTER);
    private final JLabel questionRight = new JLabel("", SwingConstants.CENTER);

    private final JLabel leftInputView = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel rightInputView = new JLabel(" ", SwingConstants.CENTER);

    private final JLabel leftScoreLabel = new JLabel("Score: 0", SwingConstants.CENTER);
    private final JLabel rightScoreLabel = new JLabel("Score: 0", SwingConstants.CENTER);

    private final JLabel controlsLeft = new JLabel("Type: 0-9 (top row) | Submit: ENTER | Back: BACKSPACE", SwingConstants.CENTER);
    private final JLabel controlsRight = new JLabel("Type: NUMPAD 0-9 | Submit: NUMPAD ENTER | Back: NUMPAD -", SwingConstants.CENTER);

    private final JLabel statusBar = new JLabel("Solve your own question. Only correct answer changes YOUR question.", SwingConstants.CENTER);

    private final TugPanel tugPanel = new TugPanel();
    private final JButton resetBtn = new JButton("Reset");

    public TugOfWarMathGame() {
        super("Two Player Math Tug-of-War (Independent Questions)");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 620);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(12, 12));

        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(10, 12, 0, 12));
        top.add(statusBar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        add(buildSidePanel(true), BorderLayout.WEST);
        add(tugPanel, BorderLayout.CENTER);
        add(buildSidePanel(false), BorderLayout.EAST);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        bottom.add(new JLabel("Keys work anywhere in the window."));
        bottom.add(resetBtn);
        add(bottom, BorderLayout.SOUTH);

        styleUI();

        // Start: each side gets its own question
        leftQ = generateQuestion();
        rightQ = generateQuestion();
        refreshUIAll();

        // key handling
        installGlobalInput();

        // reset
        resetBtn.addActionListener(e -> resetGame());

        setVisible(true);
    }

    private void styleUI() {
        Font titleF = new Font("Segoe UI", Font.BOLD, 18);
        Font qF = new Font("Segoe UI", Font.BOLD, 28);
        Font inputF = new Font("Consolas", Font.BOLD, 28);
        Font scoreF = new Font("Segoe UI", Font.BOLD, 18);

        leftTitle.setFont(titleF);
        rightTitle.setFont(titleF);

        questionLeft.setFont(qF);
        questionRight.setFont(qF);

        leftInputView.setFont(inputF);
        rightInputView.setFont(inputF);

        leftScoreLabel.setFont(scoreF);
        rightScoreLabel.setFont(scoreF);

        controlsLeft.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        controlsRight.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        statusBar.setFont(new Font("Segoe UI", Font.BOLD, 16));
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 210, 210)),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        statusBar.setOpaque(true);
        statusBar.setBackground(new Color(250, 250, 250));

        decorateInputLabel(leftInputView);
        decorateInputLabel(rightInputView);

        resetBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
    }

    private void decorateInputLabel(JLabel lbl) {
        lbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(120, 120, 120), 2),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        lbl.setOpaque(true);
        lbl.setBackground(Color.WHITE);
    }

    private JPanel buildSidePanel(boolean isLeft) {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setPreferredSize(new Dimension(340, 0));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200)),
                BorderFactory.createEmptyBorder(18, 14, 18, 14)
        ));
        card.setBackground(isLeft ? new Color(235, 247, 255) : new Color(255, 240, 235));

        JPanel content = new JPanel(new GridLayout(0, 1, 10, 10));
        content.setOpaque(false);

        if (isLeft) {
            content.add(leftTitle);
            content.add(new JLabel("Your Question:", SwingConstants.CENTER));
            content.add(questionLeft);
            content.add(new JLabel("Your Answer:", SwingConstants.CENTER));
            content.add(leftInputView);
            content.add(leftScoreLabel);
            content.add(controlsLeft);
        } else {
            content.add(rightTitle);
            content.add(new JLabel("Your Question:", SwingConstants.CENTER));
            content.add(questionRight);
            content.add(new JLabel("Your Answer:", SwingConstants.CENTER));
            content.add(rightInputView);
            content.add(rightScoreLabel);
            content.add(controlsRight);
        }

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    // ================= Input handling =================
    private void installGlobalInput() {
        // Use root key bindings for digits & backspace, and dispatcher for ENTER location
        JRootPane root = getRootPane();
        InputMap im = root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = root.getActionMap();

        // LEFT digits: TOP ROW 0..9
        for (int d = 0; d <= 9; d++) {
            final int digit = d;
            int keyCode = KeyEvent.VK_0 + d;
            String actionKey = "L_DIGIT_" + d;
            im.put(KeyStroke.getKeyStroke(keyCode, 0), actionKey);
            am.put(actionKey, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    appendDigit(leftBuf, digit);
                    refreshInputsOnly();
                }
            });
        }

        // RIGHT digits: NUMPAD 0..9
        for (int d = 0; d <= 9; d++) {
            final int digit = d;
            int keyCode = KeyEvent.VK_NUMPAD0 + d;
            String actionKey = "R_DIGIT_" + d;
            im.put(KeyStroke.getKeyStroke(keyCode, 0), actionKey);
            am.put(actionKey, new AbstractAction() {
                @Override public void actionPerformed(ActionEvent e) {
                    appendDigit(rightBuf, digit);
                    refreshInputsOnly();
                }
            });
        }

        // LEFT backspace: BACKSPACE
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "L_BACK");
        am.put("L_BACK", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                backspace(leftBuf);
                refreshInputsOnly();
            }
        });

        // RIGHT backspace: NUMPAD '-' (subtract)
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, 0), "R_BACK");
        am.put("R_BACK", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                backspace(rightBuf);
                refreshInputsOnly();
            }
        });

        // ENTER handling: detect STANDARD vs NUMPAD enter reliably
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(new KeyEventDispatcher() {
            @Override public boolean dispatchKeyEvent(KeyEvent e) {
                if (e.getID() != KeyEvent.KEY_PRESSED) return false;

                if (e.getKeyCode() == KeyEvent.VK_ENTER && e.getKeyLocation() == KeyEvent.KEY_LOCATION_STANDARD) {
                    // LEFT submit (standard enter)
                    submitLeft();
                    return true;
                }

                if (e.getKeyCode() == KeyEvent.VK_ENTER && e.getKeyLocation() == KeyEvent.KEY_LOCATION_NUMPAD) {
                    // RIGHT submit (numpad enter)
                    submitRight();
                    return true;
                }

                return false;
            }
        });
    }

    private void appendDigit(StringBuilder buf, int digit) {
        if (buf.length() == 1 && buf.charAt(0) == '0') buf.setLength(0);
        if (buf.length() < 8) buf.append(digit);
    }

    private void backspace(StringBuilder buf) {
        if (buf.length() > 0) buf.deleteCharAt(buf.length() - 1);
    }

    private Integer parseBuffer(StringBuilder buf) {
        if (buf.length() == 0) return null;
        try { return Integer.parseInt(buf.toString()); }
        catch (Exception ex) { return null; }
    }

    // ================= Game logic =================
    private void submitLeft() {
        if (isGameOver()) return;

        Integer ans = parseBuffer(leftBuf);
        if (ans != null && ans == leftQ.answer) {
            scoreLeft++;
            ropePosition -= MOVE_STEP;
            statusBar.setText("LEFT correct! Rope pulled LEFT.");
            // Change ONLY left question
            leftQ = generateQuestion();
            leftBuf.setLength(0);
            refreshUIAll();
        } else {
            statusBar.setText("LEFT wrong. Question stays the same.");
            // Do NOT change question, just keep input (or clear input)
            leftBuf.setLength(0);
            refreshInputsOnly();
        }

        checkWin();
    }

    private void submitRight() {
        if (isGameOver()) return;

        Integer ans = parseBuffer(rightBuf);
        if (ans != null && ans == rightQ.answer) {
            scoreRight++;
            ropePosition += MOVE_STEP;
            statusBar.setText("RIGHT correct! Rope pulled RIGHT.");
            // Change ONLY right question
            rightQ = generateQuestion();
            rightBuf.setLength(0);
            refreshUIAll();
        } else {
            statusBar.setText("RIGHT wrong. Question stays the same.");
            rightBuf.setLength(0);
            refreshInputsOnly();
        }

        checkWin();
    }

    private void refreshInputsOnly() {
        leftInputView.setText(leftBuf.length() == 0 ? " " : leftBuf.toString());
        rightInputView.setText(rightBuf.length() == 0 ? " " : rightBuf.toString());
    }

    private void refreshUIAll() {
        questionLeft.setText(leftQ.text);
        questionRight.setText(rightQ.text);

        leftScoreLabel.setText("Score: " + scoreLeft);
        rightScoreLabel.setText("Score: " + scoreRight);

        refreshInputsOnly();
        tugPanel.repaint();
    }

    private void resetGame() {
        ropePosition = 0;
        scoreLeft = 0;
        scoreRight = 0;

        leftBuf.setLength(0);
        rightBuf.setLength(0);

        leftQ = generateQuestion();
        rightQ = generateQuestion();

        statusBar.setText("Game reset. Solve your own question.");
        refreshUIAll();
    }

    private void checkWin() {
        if (ropePosition <= -WIN_DISTANCE) endGame("LEFT PLAYER wins!");
        else if (ropePosition >= WIN_DISTANCE) endGame("RIGHT PLAYER wins!");
    }

    private boolean isGameOver() {
        return ropePosition <= -WIN_DISTANCE || ropePosition >= WIN_DISTANCE;
    }

    private void endGame(String msg) {
        statusBar.setText(msg + " Press Reset to play again.");
        JOptionPane.showMessageDialog(this, msg, "Game Over", JOptionPane.INFORMATION_MESSAGE);
    }

    // ===== Question generation (+, -, *, / integer) =====
    private Question generateQuestion() {
        char[] ops = new char[]{'+', '-', '*', '/'};
        char op = ops[random.nextInt(4)];

        int a, b, ans;

        if (op == '+') {
            a = random.nextInt(80) + 10;
            b = random.nextInt(80) + 10;
            ans = a + b;
        } else if (op == '-') {
            a = random.nextInt(99) + 1;
            b = random.nextInt(99) + 1;
            if (b > a) { int t = a; a = b; b = t; }
            ans = a - b;
        } else if (op == '*') {
            a = random.nextInt(20) + 1;
            b = random.nextInt(20) + 1;
            ans = a * b;
        } else { // division
            b = random.nextInt(19) + 2;      // 2..20
            ans = random.nextInt(20) + 1;    // 1..20
            a = ans * b;
        }

        return new Question(a + " " + op + " " + b + " = ?", ans);
    }

    private static class Question {
        final String text;
        final int answer;
        Question(String t, int a) { text = t; answer = a; }
    }

    // ===== Center drawing =====
    private class TugPanel extends JPanel {
        TugPanel() {
            setBackground(new Color(245, 245, 245));
            setBorder(BorderFactory.createLineBorder(new Color(210, 210, 210)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);

            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            int centerX = w / 2;
            int ropeY = h / 2 + 20;

            int leftX = centerX - (int)(w * 0.33);
            int rightX = centerX + (int)(w * 0.33);

            // Win lines
            g2.setColor(new Color(190, 190, 190));
            g2.setStroke(new BasicStroke(3));
            g2.drawLine(leftX, ropeY - 90, leftX, ropeY + 90);
            g2.drawLine(rightX, ropeY - 90, rightX, ropeY + 90);

            // Rope
            g2.setStroke(new BasicStroke(10));
            g2.setColor(new Color(160, 120, 60));
            g2.drawLine(leftX, ropeY, rightX, ropeY);

            // Marker position
            double t = (ropePosition + WIN_DISTANCE) / (double)(2 * WIN_DISTANCE);
            int markerX = (int)(leftX + t * (rightX - leftX));

            // Flag + knot
            g2.setStroke(new BasicStroke(3));
            g2.setColor(Color.BLACK);
            g2.drawLine(markerX, ropeY, markerX, ropeY - 110);

            g2.setColor(new Color(220, 60, 60));
            g2.fillRoundRect(markerX, ropeY - 110, 68, 32, 10, 10);
            g2.setColor(Color.BLACK);
            g2.drawRoundRect(markerX, ropeY - 110, 68, 32, 10, 10);

            g2.setColor(new Color(60, 60, 60));
            g2.fillOval(markerX - 12, ropeY - 12, 24, 24);

            // Players
            drawStickPerson(g2, leftX - 150, ropeY + 40, true);
            drawStickPerson(g2, rightX + 150, ropeY + 40, false);

            // Hands to rope
            g2.setStroke(new BasicStroke(4));
            g2.setColor(Color.DARK_GRAY);
            g2.drawLine(leftX - 75, ropeY - 15, leftX, ropeY);
            g2.drawLine(rightX + 75, ropeY - 15, rightX, ropeY);

            // Labels
            g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
            g2.setColor(Color.BLACK);
            g2.drawString("LEFT WIN", leftX - 45, ropeY + 120);
            g2.drawString("RIGHT WIN", rightX - 55, ropeY + 120);

            g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            g2.drawString("Rope Position: " + ropePosition, centerX - 75, 28);
        }

        private void drawStickPerson(Graphics2D g2, int x, int y, boolean facingRight) {
            int headR = 20;
            int headX = x;
            int headY = y - 110;

            g2.setColor(new Color(50, 50, 50));
            g2.setStroke(new BasicStroke(4));

            // Head
            g2.drawOval(headX - headR, headY - headR, headR * 2, headR * 2);

            // Body
            int bodyTopX = headX;
            int bodyTopY = headY + headR;
            int bodyBotX = headX;
            int bodyBotY = y - 35;
            g2.drawLine(bodyTopX, bodyTopY, bodyBotX, bodyBotY);

            // Legs
            g2.drawLine(bodyBotX, bodyBotY, bodyBotX - 22, y);
            g2.drawLine(bodyBotX, bodyBotY, bodyBotX + 22, y);

            // Arms
            int armY = y - 70;
            int armOutX = facingRight ? (headX + 70) : (headX - 70);
            g2.drawLine(headX, armY, armOutX, armY - 25);

            // Shirt
            g2.setColor(facingRight ? new Color(90, 140, 220) : new Color(220, 120, 90));
            g2.fillRoundRect(headX - 22, headY + 20, 44, 40, 10, 10);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(TugOfWarMathGame::new);
    }
}
