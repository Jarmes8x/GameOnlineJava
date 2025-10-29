import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;

public class GamePanel extends JPanel implements KeyListener {
    private Image background;
    private JButton backButton;
    private Client client;
    private Player localPlayer;
    private final Map<String, Player> allPlayers = new LinkedHashMap<>();
    private final List<Sword> swords = new ArrayList<>();
    private Timer gameTimer;
    private Timer networkTimer;
    private int lastSentX = -1, lastSentY = -1;
    // ===== โค้ดเวอร์ชันใหม่ต้องมี 2 บรรทัดนี้ =====
    private String lastSentFacing = "";
    private boolean lastSentMoving = false;
    // =====================================
    private final int groundTopY = 200;
    private final int groundBottomY = 520;
    private boolean gameStarted = false;
    private boolean gameOver = false;
    private boolean isSpectator = false;
    private final List<String> rankings = new ArrayList<>();
    private JButton readyButton;
    private final List<Point> graves = new ArrayList<>();
    private Image graveImage;

    public GamePanel() {
        var url = getClass().getResource("/assets/background.png"); 
        if (url != null) background = new ImageIcon(url).getImage();
        
        setPreferredSize(new Dimension(800, 600));
        setLayout(null);

        setFocusable(true);
        requestFocusInWindow();
        addKeyListener(this);
        
        try {
            var graveUrl = getClass().getResource("/assets/player/Grave.png");
            if (graveUrl != null) {
                graveImage = new ImageIcon(graveUrl).getImage();
            }
        } catch (Exception e) {
            System.err.println("Grave image not found!");
        }

        readyButton = new JButton("READY");
        readyButton.setBounds(325, 500, 150, 40);
        readyButton.setFont(new Font("Arial", Font.BOLD, 20));
        readyButton.setFocusable(false);
        readyButton.addActionListener(e -> client.sendMessage("READY"));
        add(readyButton);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (gameStarted && !gameOver && !isSpectator && localPlayer != null && localPlayer.hasSword()) {
                    client.sendMessage("ATTACK");
                    localPlayer.attack();
                }
            }
        });

        gameTimer = new Timer(1000 / 60, e -> {
            updateLocalPlayerMovement();
            for (Player p : allPlayers.values()) {
                p.update();
            }
            repaint();
        });
        gameTimer.start();

        networkTimer = new Timer(50, e -> sendMovementToServer());
        networkTimer.start();
    }

    public void setClient(Client c) {
        this.client = c;
        backButton = new JButton("← Back");
        backButton.setBounds(10, 10, 100, 35);
        backButton.addActionListener(e -> {
            gameTimer.stop();
            networkTimer.stop();
            client.backToMainMenu();
        });
        add(backButton);
    }

    public void setLocalPlayer(String name, String spritePath) {
        this.localPlayer = new Player(name, spritePath, true);
        allPlayers.put(name, this.localPlayer);
        requestFocusInWindow();
    }

    private void updateLocalPlayerMovement() {
        if (localPlayer != null && gameStarted && !gameOver && !isSpectator) {
            localPlayer.updateMovement(getWidth(), getHeight());
            localPlayer.clampToGround(groundTopY, groundBottomY, getWidth());

            if (!localPlayer.hasSword()) {
                for (int i = 0; i < swords.size(); i++) {
                    Sword sword = swords.get(i);
                    if (!sword.isPickedUp() && sword.isInRange(localPlayer.getX(), localPlayer.getY())) {
                        client.sendMessage("PICKUP_SWORD:" + i);
                        break;
                    }
                }
            }
        }
    }

    // ===== ตรวจสอบให้แน่ใจว่าเมธอดนี้เป็นเวอร์ชันล่าสุด =====
    private void sendMovementToServer() {
        if (client == null || localPlayer == null || !gameStarted || gameOver || isSpectator) return;
        
        int x = localPlayer.getX();
        int y = localPlayer.getY();
        String facing = localPlayer.getFacingDirection();
        boolean isMoving = localPlayer.isMoving();

        if (x != lastSentX || y != lastSentY || !facing.equals(lastSentFacing) || isMoving != lastSentMoving) {
            // โค้ดใหม่จะส่ง 4 ค่า (x, y, facing, isMoving)
            client.sendMessage("MOVE:" + x + ":" + y + ":" + facing + ":" + isMoving);
            lastSentX = x;
            lastSentY = y;
            lastSentFacing = facing;
            lastSentMoving = isMoving;
        }
    }
    // =================================================

    public void processServerMessage(String message) {
        try {
            if (message.startsWith("STATE")) {
                if (gameOver) return;
                String[] stateParts = message.split("\\|");
                String playerData = stateParts[0];

                String[] playerTokens = playerData.split(":");
                Set<String> activePlayerNames = new HashSet<>();
                for (int i = 1; i < playerTokens.length; i++) {
                    String[] pData = playerTokens[i].split(",");
                    String name = pData[0];
                    activePlayerNames.add(name);

                    Player p = allPlayers.computeIfAbsent(name, n -> new Player(n, "/assets/" + pData[5] + "/", (localPlayer != null && n.equals(localPlayer.getName()))));
                    
                    p.syncFromServer(
                            Integer.parseInt(pData[1]),
                            Integer.parseInt(pData[2]),
                            Integer.parseInt(pData[3]),
                            Boolean.parseBoolean(pData[4]),
                            Boolean.parseBoolean(pData[6]),
                            Boolean.parseBoolean(pData[7]),
                            pData[8], // actionState
                            pData[9]  // facingDirection
                    );
                }
                allPlayers.keySet().retainAll(activePlayerNames);

                swords.clear();
                if (stateParts.length > 1 && stateParts[1].startsWith("SWORDS")) {
                    String swordData = stateParts[1];
                    String[] swordTokens = swordData.split(":");
                    for (int i = 1; i < swordTokens.length; i++) {
                        String[] sData = swordTokens[i].split(",");
                        Sword s = new Sword(Integer.parseInt(sData[0]), Integer.parseInt(sData[1]));
                        if (Boolean.parseBoolean(sData[2])) s.pickup();
                        swords.add(s);
                    }
                }
                
                graves.clear();
                if (stateParts.length > 2 && stateParts[2].startsWith("GRAVES")) {
                    String graveData = stateParts[2];
                    String[] graveTokens = graveData.split(":");
                    for (int i = 1; i < graveTokens.length; i++) {
                        String[] gData = graveTokens[i].split(",");
                        int x = Integer.parseInt(gData[0]);
                        int y = Integer.parseInt(gData[1]);
                        graves.add(new Point(x, y));
                    }
                }
            } else if (message.equals("START_GAME")) {
                gameStarted = true;
                gameOver = false;
                isSpectator = false;
                rankings.clear();
                repaint();
            } else if (message.startsWith("DEAD:")) {
                String deadPlayerName = message.split(":")[1];
                if (!rankings.contains(deadPlayerName)) {
                    rankings.add(deadPlayerName);
                }
            } else if (message.startsWith("WINNER:")) {
                String winnerName = message.split(":")[1];
                if (!winnerName.equalsIgnoreCase("NO ONE") && !rankings.contains(winnerName)) {
                    rankings.add(0, winnerName);
                }
                gameOver = true;
                gameStarted = false;
                client.showGameOverScreen(rankings);
            }
        } catch (Exception ex) {
            System.err.println("Error processing message: " + message);
            ex.printStackTrace();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background != null) g.drawImage(background, 0, 0, getWidth(), getHeight(), this);

        if (gameOver) {
            // Do nothing
        } else if (gameStarted) {
            readyButton.setVisible(false);
            backButton.setVisible(true);

            if (graveImage != null) {
                for (Point p : graves) {
                    g.drawImage(graveImage, p.x, p.y, 64, 64, null);
                }
            }

            for (Sword s : swords) {
                s.draw(g);
            }
            
            for (Player p : allPlayers.values()) {
                if (p.isAlive()) {
                    p.draw(g);
                }
            }
        } else { // Lobby
            readyButton.setVisible(true);
            backButton.setVisible(false);
            drawLobby(g);
        }
    }

    private void drawLobby(Graphics g) {
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(150, 100, 500, 380);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 30));
        g.drawString("LOBBY", 350, 140);

        int yPos = 180;
        g.setFont(new Font("Arial", Font.PLAIN, 20));
        if (localPlayer != null && allPlayers.get(localPlayer.getName()) != null) {
            for (Player p : allPlayers.values()) {
                String status = p.isReady() ? " [READY]" : " [Not Ready]";
                g.setColor(p.isReady() ? Color.GREEN : Color.YELLOW);
                g.drawString(p.getName() + status, 200, yPos);
                yPos += 40;
            }

            if (localPlayer.isReady()) {
                readyButton.setText("CANCEL");
                readyButton.setBackground(Color.ORANGE);
            } else {
                readyButton.setText("READY");
                readyButton.setBackground(Color.CYAN);
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (localPlayer == null || !gameStarted || gameOver || isSpectator) return;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> localPlayer.setMovingLeft(true);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> localPlayer.setMovingRight(true);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> localPlayer.setMovingUp(true);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> localPlayer.setMovingDown(true);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (localPlayer == null || !gameStarted || gameOver || isSpectator) return;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_A, KeyEvent.VK_LEFT -> localPlayer.setMovingLeft(false);
            case KeyEvent.VK_D, KeyEvent.VK_RIGHT -> localPlayer.setMovingRight(false);
            case KeyEvent.VK_W, KeyEvent.VK_UP -> localPlayer.setMovingUp(false);
            case KeyEvent.VK_S, KeyEvent.VK_DOWN -> localPlayer.setMovingDown(false);
        }
    }
    
    @Override
    public void keyTyped(KeyEvent e) {}
}