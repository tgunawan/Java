package UI;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class layout2 {
    private static final int MAX_HP = 100;
    private static final Path LOG_FILE = Paths.get("UI", "rpg_battle_log.txt");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final JFrame frame = new JFrame("Forest Quest - Mini RPG");
    private final JTextArea battleLog = new JTextArea();
    private final BattleScene battleScene = new BattleScene();
    private final JButton itemButton = new JButton("Item (3)");
    private final Random random = new Random();
    private int playerHp = MAX_HP;
    private int enemyHp = MAX_HP;
    private int potions = 3;
    private boolean battleOver;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,
                        "Tema sistem tidak dapat digunakan. Tema bawaan Swing akan dipakai.\n" + ex.getMessage(),
                        "Peringatan", JOptionPane.WARNING_MESSAGE);
            }
            new layout2().show();
        });
    }

    private void show() {
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(700, 500));
        frame.setSize(900, 650);
        frame.setLocationRelativeTo(null);
        frame.setJMenuBar(createMenuBar());

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        mainPanel.add(battleScene, BorderLayout.CENTER);
        mainPanel.add(createControls(), BorderLayout.SOUTH);
        frame.setContentPane(mainPanel);

        battleLog.setEditable(false);
        battleLog.setLineWrap(true);
        battleLog.setWrapStyleWord(true);
        battleLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        loadHistory();
        logAction("Pertarungan dimulai! Slime hutan menghadangmu.");
        updateBattleScene();
        frame.setVisible(true);
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("File");
        JMenuItem saveItem = new JMenuItem("Simpan log");
        JMenuItem loadItem = new JMenuItem("Muat ulang log");
        JMenuItem clearItem = new JMenuItem("Hapus file log");

        saveItem.addActionListener(e -> saveHistory());
        loadItem.addActionListener(e -> loadHistory());
        clearItem.addActionListener(e -> clearHistory());
        fileMenu.add(saveItem);
        fileMenu.add(loadItem);
        fileMenu.addSeparator();
        fileMenu.add(clearItem);

        JMenu gameMenu = new JMenu("Game");
        JMenuItem newBattleItem = new JMenuItem("Pertarungan baru");
        newBattleItem.addActionListener(e -> startNewBattle());
        gameMenu.add(newBattleItem);

        menuBar.add(fileMenu);
        menuBar.add(gameMenu);
        return menuBar;
    }

    private JPanel createControls() {
        JPanel controls = new JPanel(new BorderLayout(12, 0));
        controls.setPreferredSize(new Dimension(0, 190));

        JScrollPane logScroll = new JScrollPane(battleLog);
        logScroll.setBorder(BorderFactory.createTitledBorder("Informasi Pertarungan"));
        controls.add(logScroll, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new java.awt.GridLayout(2, 2, 8, 8));
        actionPanel.setBorder(BorderFactory.createTitledBorder("Aksi"));
        actionPanel.setPreferredSize(new Dimension(290, 0));

        JButton attackButton = new JButton("Attack");
        JButton defenceButton = new JButton("Defence");
        itemButton.setText("Item (" + potions + ")");
        JButton runButton = new JButton("Run");

        attackButton.addActionListener(e -> attack());
        defenceButton.addActionListener(e -> defend());
        itemButton.addActionListener(e -> useItem(itemButton));
        runButton.addActionListener(e -> runAway());

        actionPanel.add(attackButton);
        actionPanel.add(defenceButton);
        actionPanel.add(itemButton);
        actionPanel.add(runButton);
        controls.add(actionPanel, BorderLayout.EAST);
        return controls;
    }

    private void attack() {
        if (battleOver) {
            return;
        }
        int damage = 10;
        enemyHp = Math.max(0, enemyHp - damage);
        logAction("Kamu menyerang Slime: " + damage + " damage.");
        if (finishIfNeeded()) {
            return;
        }
        enemyTurn(false);
    }

    private void defend() {
        if (battleOver) {
            return;
        }
        logAction("Kamu bersiap bertahan. Damage serangan berikutnya berkurang.");
        enemyTurn(true);
    }

    private void useItem(JButton itemButton) {
        if (battleOver) {
            return;
        }
        if (potions == 0) {
            logAction("Potion habis! Tidak ada item yang bisa digunakan.");
            return;
        }
        if (playerHp == MAX_HP) {
            logAction("HP masih penuh. Simpan potion untuk nanti.");
            return;
        }

        potions--;
        int previousHp = playerHp;
        playerHp = Math.min(MAX_HP, playerHp + 20);
        logAction("Menggunakan potion: memulihkan " + (playerHp - previousHp)
                + " HP. Potion tersisa: " + potions + ".");
        itemButton.setText("Item (" + potions + ")");
        enemyTurn(false);
    }

    private void runAway() {
        if (battleOver) {
            return;
        }
        if (random.nextInt(100) < 40) {
            logAction("Kamu berhasil kabur dari pertarungan!");
            battleOver = true;
            updateBattleScene();
            return;
        }
        logAction("Kamu mencoba kabur, tetapi gagal!");
        enemyTurn(false);
    }

    private void enemyTurn(boolean defending) {
        int damage = 5 + random.nextInt(6);
        if (defending) {
            damage = Math.max(1, damage / 2);
        }
        playerHp = Math.max(0, playerHp - damage);
        logAction("Slime menyerangmu: " + damage + " damage."
                + (defending ? " Pertahanan mengurangi serangan." : ""));
        finishIfNeeded();
        updateBattleScene();
    }

    private boolean finishIfNeeded() {
        if (enemyHp == 0) {
            logAction("Slime kalah! Kamu memenangkan pertarungan.");
            battleOver = true;
        } else if (playerHp == 0) {
            logAction("HP habis. Kamu kalah dalam pertarungan.");
            battleOver = true;
        }
        updateBattleScene();
        return battleOver;
    }

    private void startNewBattle() {
        playerHp = MAX_HP;
        enemyHp = MAX_HP;
        potions = 3;
        battleOver = false;
        itemButton.setText("Item (" + potions + ")");
        logAction("Pertarungan baru dimulai. Slime hutan kembali!");
        updateBattleScene();
    }

    private void logAction(String message) {
        String entry = "[" + LocalTime.now().format(TIME_FORMAT) + "] " + message;
        battleLog.append(entry + System.lineSeparator());
        battleLog.setCaretPosition(battleLog.getDocument().getLength());
        try {
            Files.createDirectories(LOG_FILE.getParent());
            Files.writeString(LOG_FILE, entry + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Aksi tercatat di layar, tetapi gagal disimpan ke " + LOG_FILE + ".\n" + ex.getMessage(),
                    "Gagal menyimpan log", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadHistory() {
        try {
            if (Files.exists(LOG_FILE)) {
                battleLog.setText(new String(Files.readAllBytes(LOG_FILE), StandardCharsets.UTF_8));
                battleLog.setCaretPosition(battleLog.getDocument().getLength());
            } else {
                battleLog.setText("");
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Gagal membaca file log " + LOG_FILE + ".\n" + ex.getMessage(),
                    "Gagal memuat log", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveHistory() {
        try {
            Files.createDirectories(LOG_FILE.getParent());
            Files.writeString(LOG_FILE, battleLog.getText(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            JOptionPane.showMessageDialog(frame, "Log tersimpan di:\n" + LOG_FILE.toAbsolutePath(),
                    "Log tersimpan", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Gagal menyimpan file log.\n" + ex.getMessage(),
                    "Gagal menyimpan log", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearHistory() {
        int choice = JOptionPane.showConfirmDialog(frame,
                "Hapus isi log dari layar dan file?", "Konfirmasi hapus log",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            Files.deleteIfExists(LOG_FILE);
            battleLog.setText("");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame,
                    "Gagal menghapus file log.\n" + ex.getMessage(),
                    "Gagal menghapus log", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateBattleScene() {
        battleScene.setBattleState(playerHp, enemyHp, potions, battleOver);
    }

    private static class BattleScene extends JPanel {
        private int playerHp = MAX_HP;
        private int enemyHp = MAX_HP;
        private int potions = 3;
        private boolean battleOver;

        BattleScene() {
            setPreferredSize(new Dimension(600, 360));
            setBorder(BorderFactory.createLineBorder(new Color(44, 53, 47), 2));
        }

        void setBattleState(int playerHp, int enemyHp, int potions, boolean battleOver) {
            this.playerHp = playerHp;
            this.enemyHp = enemyHp;
            this.potions = potions;
            this.battleOver = battleOver;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int width = getWidth();
            int height = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(126, 190, 213),
                    0, height, new Color(226, 218, 166)));
            g.fillRect(0, 0, width, height);

            g.setColor(new Color(79, 133, 95));
            g.fillOval(-width / 8, height / 3, width / 2, height / 2);
            g.fillOval(width / 3, height / 4, width * 3 / 4, height * 3 / 4);
            g.setColor(new Color(77, 119, 68));
            g.fillRect(0, height * 2 / 3, width, height / 3);

            g.setColor(new Color(31, 48, 40, 170));
            g.fillRoundRect(18, 14, width - 36, 76, 16, 16);
            g.setColor(Color.WHITE);
            g.setFont(getFont().deriveFont(Font.BOLD, 22f));
            g.drawString("FOREST ENCOUNTER", 34, 43);
            g.setFont(getFont().deriveFont(Font.PLAIN, 14f));
            g.drawString("Hero  HP " + playerHp + "/" + MAX_HP + "     Potions " + potions,
                    34, 69);
            drawHealthBar(g, 34, 77, 170, playerHp, new Color(78, 201, 111));
            g.drawString("Forest Slime  HP " + enemyHp + "/" + MAX_HP, width - 235, 69);
            drawHealthBar(g, width - 235, 77, 190, enemyHp, new Color(236, 97, 82));

            int floor = height * 2 / 3;
            int heroX = width / 3;
            int enemyX = width * 2 / 3;
            g.setColor(new Color(40, 51, 45, 70));
            g.fillOval(heroX - 40, floor - 5, 80, 18);
            g.fillOval(enemyX - 42, floor - 5, 84, 18);
            drawHero(g, heroX, floor);
            drawSlime(g, enemyX, floor);

            String status = battleOver ? "Pertarungan selesai - pilih Game > Pertarungan baru"
                    : "Pilih aksi di bawah";
            g.setFont(getFont().deriveFont(Font.BOLD, 16f));
            FontMetrics metrics = g.getFontMetrics();
            int textWidth = metrics.stringWidth(status);
            g.setColor(new Color(255, 255, 255, 220));
            g.fillRoundRect((width - textWidth) / 2 - 14, height - 42,
                    textWidth + 28, 28, 14, 14);
            g.setColor(new Color(37, 49, 39));
            g.drawString(status, (width - textWidth) / 2, height - 22);
            g.dispose();
        }

        private void drawHealthBar(Graphics2D g, int x, int y, int width, int hp, Color color) {
            g.setColor(new Color(35, 44, 39));
            g.fillRoundRect(x, y, width, 9, 8, 8);
            g.setColor(color);
            g.fillRoundRect(x, y, width * hp / MAX_HP, 9, 8, 8);
        }

        private void drawHero(Graphics2D g, int x, int floor) {
            g.setColor(new Color(52, 69, 130));
            g.fillRoundRect(x - 25, floor - 72, 50, 60, 16, 16);
            g.setColor(new Color(237, 191, 142));
            g.fillOval(x - 19, floor - 111, 38, 38);
            g.setColor(new Color(81, 50, 35));
            g.fillArc(x - 22, floor - 116, 44, 30, 0, 180);
            g.setColor(new Color(229, 222, 192));
            g.fillRoundRect(x + 18, floor - 69, 8, 62, 6, 6);
            g.setColor(new Color(160, 173, 187));
            g.fillPolygon(new int[]{x + 17, x + 27, x + 21},
                    new int[]{floor - 69, floor - 69, floor - 94}, 3);
            g.setColor(new Color(38, 42, 49));
            g.fillRoundRect(x - 22, floor - 20, 17, 22, 7, 7);
            g.fillRoundRect(x + 5, floor - 20, 17, 22, 7, 7);
        }

        private void drawSlime(Graphics2D g, int x, int floor) {
            g.setColor(new Color(57, 175, 113));
            g.fillOval(x - 49, floor - 84, 98, 77);
            g.setColor(new Color(112, 225, 160));
            g.fillOval(x - 25, floor - 72, 30, 17);
            g.setColor(new Color(28, 56, 45));
            g.fillOval(x - 20, floor - 53, 8, 12);
            g.fillOval(x + 12, floor - 53, 8, 12);
            g.drawArc(x - 10, floor - 49, 21, 17, 200, 140);
        }
    }
}
