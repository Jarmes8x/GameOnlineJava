import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import javax.swing.Timer;

public class GamePanel extends JPanel implements KeyListener {
    private Image background;
    private JButton backButton;
    private Client client;

    private Player localPlayer;
    private Map<String, Player> otherPlayers;

    private Timer gameTimer;
    private Timer networkTimer;

    private int lastSentX = -1, lastSentY = -1;

    private final int groundTopY = 200;
    private final int groundBottomY = 520;

    // ✅ ระบบดาบ
    private Sword sword;
    private boolean swordPickedUp = false;

    public GamePanel() {
        var url = getClass().getResource("/assets/background.png");
        if (url != null) {
            background = new ImageIcon(url).getImage();
        } else {
            System.err.println("❌ ไม่พบไฟล์ background.png ใน /assets/");
        }

        setPreferredSize(new Dimension(800, 600));
        setLayout(null);

        otherPlayers = new HashMap<>();

        // ✅ สร้างดาบที่ตำแหน่งกลางพื้น
        sword = new Sword(380, 350);

        setFocusable(true);
        requestFocusInWindow();
        addKeyListener(this);

        gameTimer = new Timer(1000 / 60, e -> {
            updateGame();
            repaint();
        });
        gameTimer.start();

        networkTimer = new Timer(50, e -> sendMovementToServer());
        networkTimer.start();
    }

    public void setClient(Client client) {
        this.client = client;

        backButton = new JButton("← Back");
        backButton.setBounds(10, 10, 100, 35);
        backButton.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Do you want to return to main menu?",
                    "Confirm",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                gameTimer.stop();
                networkTimer.stop();
                client.backToMainMenu();
            }
        });
        add(backButton);
    }

    public void setLocalPlayer(String name, String spritePath) {
        localPlayer = new Player(name, spritePath, true);
        requestFocusInWindow();
    }

    private void updateGame() {
        if (localPlayer != null) {
            localPlayer.updateMovement(getWidth(), getHeight());
            localPlayer.clampToGround(groundTopY, groundBottomY, getWidth());

            // ✅ ตรวจสอบว่าเข้าใกล้ดาบหรือไม่
            if (!swordPickedUp && sword.isInRange(localPlayer.getX(), localPlayer.getY())) {
                // ส่งคำขอหยิบดาบไปยัง server
                client.sendMessage("PICKUP_SWORD");
            }
        }
        
        for (Player player : otherPlayers.values()) {
            player.updateAnimation();
        }
    }

    private void sendMovementToServer() {
        if (client != null && localPlayer != null) {
            int currentX = localPlayer.getX();
            int currentY = localPlayer.getY();

            if (currentX != lastSentX || currentY != lastSentY || localPlayer.isMoving()) {
                String message = "MOVE:" + currentX + ":" + currentY + ":" +
                        localPlayer.getMovementData();
                client.sendMessage(message);
                lastSentX = currentX;
                lastSentY = currentY;
            }
        }
    }

    public void processServerMessage(String message) {
        if (message.startsWith("STATE")) {
            String[] parts = message.split(":");
            Set<String> activePlayers = new HashSet<>();

            for (int i = 1; i < parts.length; i += 5) {
                if (i + 4 < parts.length) {
                    try {
                        String playerName = parts[i];
                        int x = Integer.parseInt(parts[i + 1]);
                        int y = Integer.parseInt(parts[i + 2]);
                        int hp = Integer.parseInt(parts[i + 3]);
                        boolean hasSword = Boolean.parseBoolean(parts[i + 4]);
                        activePlayers.add(playerName);

                        if (localPlayer != null && playerName.equals(localPlayer.getName())) {
                            localPlayer.syncFromServer(x, y, hp, hasSword);
                        } else {
                            otherPlayers.computeIfAbsent(playerName,
                                    n -> new Player(n, "/assets/player", false));
                            otherPlayers.get(playerName).syncFromServer(x, y, hp, hasSword);
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
            otherPlayers.keySet().retainAll(activePlayers);
            repaint();
        } 
        // ✅ รับข้อความว่ามีคนหยิบดาบแล้ว
        else if (message.startsWith("SWORD_PICKED:")) {
            String winnerName = message.split(":")[1];
            swordPickedUp = true;
            sword.pickup();
            
            if (localPlayer != null && winnerName.equals(localPlayer.getName())) {
                localPlayer.pickupSword();
                JOptionPane.showMessageDialog(this, 
                    "🗡️ You got the sword!", 
                    "Sword Pickup", 
                    JOptionPane.INFORMATION_MESSAGE);
            }
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (background != null) {
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        } else {
            g.setColor(Color.BLACK);
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        // ✅ วาดดาบ (ถ้ายังไม่ถูกหยิบ)
        if (!swordPickedUp) {
            sword.draw(g);
        }

        for (Player player : otherPlayers.values()) {
            player.draw(g);
        }

        if (localPlayer != null) {
            localPlayer.draw(g);
        }

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        if (localPlayer != null) {
            g.drawString("Pos: (" + localPlayer.getX() + "," + localPlayer.getY() + ")", 10, 580);
            g.drawString("Players: " + (otherPlayers.size() + 1), 120, 580);
            if (localPlayer.hasSword()) {
                g.setColor(Color.YELLOW);
                g.drawString("🗡️ Has Sword", 240, 580);
            }
        }
    }

    @Override public void keyPressed(KeyEvent e) {
        if (localPlayer == null) return;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> localPlayer.setMovingLeft(true);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> localPlayer.setMovingRight(true);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> localPlayer.setMovingUp(true);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> localPlayer.setMovingDown(true);
        }
    }

    @Override public void keyReleased(KeyEvent e) {
        if (localPlayer == null) return;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> localPlayer.setMovingLeft(false);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> localPlayer.setMovingRight(false);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> localPlayer.setMovingUp(false);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> localPlayer.setMovingDown(false);
        }
    }

    @Override public void keyTyped(KeyEvent e) {}
}