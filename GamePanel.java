import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

public class GamePanel extends JPanel implements KeyListener {
    private Image background;
    private JButton backButton;
    private Client client;
    
    // Players
    private Player localPlayer;  // ตัวเราเอง
    private Map<String, Player> otherPlayers; // ผู้เล่นคนอื่นๆ
    
    // Game loop
    private Timer gameTimer;
    private final int FPS = 60;
    
    public GamePanel() {
        // โหลดรูป background.png
        background = new ImageIcon("assets/background.png").getImage();
        setPreferredSize(new Dimension(800, 600));
        setLayout(null);
        
        otherPlayers = new HashMap<>();
        
        // ตั้งค่าให้ panel รับ keyboard input ได้
        setFocusable(true);
        requestFocusInWindow();
        addKeyListener(this);
        
        // สร้าง game loop (60 FPS)
        gameTimer = new Timer(1000 / FPS, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                updateGame();
                repaint();
            }
        });
        gameTimer.start();
    }

    public void setClient(Client client) {
        this.client = client;
        
        // สร้างปุ่ม Back
        backButton = new JButton("← Back");
        backButton.setBounds(10, 10, 100, 35);
        backButton.setFont(new Font("Arial", Font.BOLD, 14));
        backButton.setBackground(new Color(255, 255, 255, 200));
        backButton.setFocusPainted(false);
        backButton.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        
        backButton.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(
                this,
                "Do you want to return to main menu?",
                "Confirm",
                JOptionPane.YES_NO_OPTION
            );
            
            if (confirm == JOptionPane.YES_OPTION) {
                gameTimer.stop();
                client.backToMainMenu();
            }
        });
        
        add(backButton);
    }
    
    public void setLocalPlayer(String name, String spritePath) {
        localPlayer = new Player(name, spritePath);
        requestFocusInWindow(); // ให้แน่ใจว่ารับ keyboard input ได้
    }
    
    private void updateGame() {
        if (localPlayer != null) {
            // อัพเดทการเคลื่อนที่ของตัวเอง
            localPlayer.updateMovement(getWidth(), getHeight());
            
            // ส่งข้อมูลตำแหน่งไปยัง server เสมอ (ทุกเฟรม)
            if (client != null) {
                sendMovementToServer();
            }
        }
    }
    
    private void sendMovementToServer() {
        if (client != null && localPlayer != null) {
            String message = "MOVE:" + localPlayer.getX() + ":" + 
                           localPlayer.getY() + ":" + 
                           localPlayer.getMovementData();
            client.sendMessage(message);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // วาด background
        g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        
        // วาดผู้เล่นคนอื่นๆ
        for (Player player : otherPlayers.values()) {
            player.draw(g);
        }
        
        // วาดตัวเราเอง (วาดทับสุด)
        if (localPlayer != null) {
            localPlayer.draw(g);
        }
        
        // แสดง FPS และข้อมูล debug
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        if (localPlayer != null) {
            g.drawString("Position: (" + localPlayer.getX() + ", " + 
                        localPlayer.getY() + ")", 10, 560);
            g.drawString("Players online: " + (otherPlayers.size() + 1), 10, 575);
        }
    }

    // รับข้อมูลจาก Server
    public void processServerMessage(String message) {
        if (message.startsWith("STATE")) {
            // Format: STATE:player1:100:200:80:player2:300:400:100
            String[] parts = message.split(":");
            
            // Clear ผู้เล่นที่ไม่อยู่ใน state แล้ว
            Set<String> activePlayers = new HashSet<>();
            
            // อัพเดทข้อมูลผู้เล่นทั้งหมด
            for (int i = 1; i < parts.length; i += 4) {
                if (i + 3 < parts.length) {
                    try {
                        String playerName = parts[i];
                        int x = Integer.parseInt(parts[i + 1]);
                        int y = Integer.parseInt(parts[i + 2]);
                        int hp = Integer.parseInt(parts[i + 3]);
                        
                        activePlayers.add(playerName);
                        
                        // ถ้าเป็นตัวเรา ไม่ต้องอัพเดทจาก server (ใช้ local position)
                        if (localPlayer != null && playerName.equals(localPlayer.getName())) {
                            localPlayer.hp = hp; // แต่อัพเดท HP
                        } else {
                            // ถ้าเป็นคนอื่น ให้อัพเดทหรือสร้างใหม่
                            if (!otherPlayers.containsKey(playerName)) {
                                otherPlayers.put(playerName, 
                                    new Player(playerName, "assets/player/2.png"));
                                System.out.println("New player joined: " + playerName);
                            }
                            otherPlayers.get(playerName).update(x, y, hp);
                        }
                    } catch (NumberFormatException e) {
                        System.err.println("Error parsing state: " + message);
                    }
                }
            }
            
            // ลบผู้เล่นที่ออกไปแล้ว
            otherPlayers.keySet().retainAll(activePlayers);
            
            repaint();
        } else if (message.startsWith("JOIN:")) {
            String playerName = message.substring(5);
            System.out.println("Player joined: " + playerName);
        } else if (message.startsWith("LEAVE:")) {
            String playerName = message.substring(6);
            otherPlayers.remove(playerName);
            System.out.println("Player left: " + playerName);
            repaint();
        }
    }

    // ==================== KEYBOARD CONTROLS ====================
    @Override
    public void keyPressed(KeyEvent e) {
        if (localPlayer == null) return;
        
        int key = e.getKeyCode();
        
        // WASD หรือ Arrow keys
        if (key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) {
            localPlayer.setMovingLeft(true);
        }
        if (key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) {
            localPlayer.setMovingRight(true);
        }
        if (key == KeyEvent.VK_W || key == KeyEvent.VK_UP) {
            localPlayer.setMovingUp(true);
        }
        if (key == KeyEvent.VK_S || key == KeyEvent.VK_DOWN) {
            localPlayer.setMovingDown(true);
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (localPlayer == null) return;
        
        int key = e.getKeyCode();
        
        if (key == KeyEvent.VK_A || key == KeyEvent.VK_LEFT) {
            localPlayer.setMovingLeft(false);
        }
        if (key == KeyEvent.VK_D || key == KeyEvent.VK_RIGHT) {
            localPlayer.setMovingRight(false);
        }
        if (key == KeyEvent.VK_W || key == KeyEvent.VK_UP) {
            localPlayer.setMovingUp(false);
        }
        if (key == KeyEvent.VK_S || key == KeyEvent.VK_DOWN) {
            localPlayer.setMovingDown(false);
        }
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // ไม่ต้องใช้
    }
}