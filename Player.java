import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import javax.swing.*;
import java.io.File;
import java.io.IOException;

public class Player {
    public String name;
    public int x, y, hp;
    
    // Sprite Animation
    private BufferedImage spriteSheet;
    private BufferedImage[] walkFrames;
    private int currentFrame = 0;
    private int animationCounter = 0;
    private final int ANIMATION_SPEED = 8; // ยิ่งน้อยยิ่งเร็ว
    private final int FRAME_COUNT = 6;
    
    // ตัวแปรสำหรับควบคุมการเคลื่อนที่
    private int speed = 5;
    private boolean movingLeft = false;
    private boolean movingRight = false;
    private boolean movingUp = false;
    private boolean movingDown = false;
    
    // ขนาดของ player (ลดลงให้พอดีกับเกม)
    private int width = 48;  // เปลี่ยนจาก 64 เป็น 48
    private int height = 48; // เปลี่ยนจาก 64 เป็น 48
    
    // ขนาดของแต่ละ sprite ใน sprite sheet
    private int spriteWidth = 16;  // ปรับตามขนาดจริงของ sprite
    private int spriteHeight = 16;

    public Player(String name, String spritePath) {
        this.name = name;
        this.x = 100;
        this.y = 400;  // เปลี่ยนจาก 300 เป็น 400 (ให้อยู่ต่ำกว่าเดิม)
        this.hp = 100;
        
        loadSpriteSheet(spritePath);
    }
    
    private void loadSpriteSheet(String path) {
        try {
            spriteSheet = ImageIO.read(new File(path));
            walkFrames = new BufferedImage[FRAME_COUNT];
            
            // ตัด sprite sheet เป็นแต่ละเฟรม
            int frameWidth = spriteSheet.getWidth() / FRAME_COUNT;
            int frameHeight = spriteSheet.getHeight();
            
            for (int i = 0; i < FRAME_COUNT; i++) {
                walkFrames[i] = spriteSheet.getSubimage(
                    i * frameWidth, 0, frameWidth, frameHeight
                );
            }
            
            System.out.println("Loaded sprite sheet: " + path);
        } catch (IOException e) {
            System.err.println("Cannot load sprite: " + path);
            e.printStackTrace();
            // สร้างเฟรมว่างถ้าโหลดไม่สำเร็จ
            walkFrames = new BufferedImage[FRAME_COUNT];
        }
    }

    public void update(int x, int y, int hp) {
        this.x = x;
        this.y = y;
        this.hp = hp;
        
        // รีเซ็ต animation counter เพื่อให้ sync กับการเคลื่อนที่
        if (this.x != x || this.y != y) {
            animationCounter = 0;
        }
    }
    
    public void updateMovement(int screenWidth, int screenHeight) {
        boolean wasMoving = isMoving();
        
        if (movingLeft) {
            x -= speed;
        }
        if (movingRight) {
            x += speed;
        }
        if (movingUp) {
            y -= speed;
        }
        if (movingDown) {
            y += speed;
        }
        
        // จำกัดไม่ให้ออกนอกหน้าจอ
        x = Math.max(0, Math.min(x, screenWidth - width));
        y = Math.max(0, Math.min(y, screenHeight - height));
        
        // อัพเดท animation ถ้ากำลังเดิน
        if (isMoving()) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
                currentFrame = (currentFrame + 1) % FRAME_COUNT;
            }
        } else {
            // ถ้าหยุดเดิน ให้คง frame ล่าสุดไว้ (ไม่รีเซ็ต)
            animationCounter = 0;
        }
    }
    
    public void setMovingLeft(boolean moving) {
        this.movingLeft = moving;
    }
    
    public void setMovingRight(boolean moving) {
        this.movingRight = moving;
    }
    
    public void setMovingUp(boolean moving) {
        this.movingUp = moving;
    }
    
    public void setMovingDown(boolean moving) {
        this.movingDown = moving;
    }
    
    public boolean isMoving() {
        return movingLeft || movingRight || movingUp || movingDown;
    }
    
    public String getMovementData() {
        StringBuilder data = new StringBuilder();
        if (movingLeft) data.append("L");
        if (movingRight) data.append("R");
        if (movingUp) data.append("U");
        if (movingDown) data.append("D");
        return data.toString();
    }

    public void draw(Graphics g) {
        // วาดตัวละครด้วย animation
        if (walkFrames != null && walkFrames[currentFrame] != null) {
            // ถ้าเดินซ้าย ให้กลับภาพ
            if (movingLeft && !movingRight) {
                g.drawImage(walkFrames[currentFrame], 
                    x + width, y, -width, height, null); // flip horizontal
            } else {
                g.drawImage(walkFrames[currentFrame], 
                    x, y, width, height, null);
            }
        } else {
            // ถ้าไม่มีรูป ใช้สี่เหลี่ยมแทน
            g.setColor(Color.GREEN);
            g.fillRect(x, y, width, height);
        }
        
        // วาด HP bar (พื้นหลังดำ)
        g.setColor(Color.BLACK);
        g.fillRect(x - 2, y - 12, hp + 4, 9);
        
        // วาด HP bar (แดง)
        g.setColor(Color.RED);
        g.fillRect(x, y - 10, hp, 5);
        
        // วาดชื่อ
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int nameWidth = fm.stringWidth(name);
        g.drawString(name, x + (width - nameWidth) / 2, y - 15);
        
        // แสดงเฟรมปัจจุบัน (debug)
        g.setColor(Color.YELLOW);
        g.setFont(new Font("Arial", Font.PLAIN, 10));
        g.drawString("Frame: " + currentFrame, x, y + height + 12);
    }
    
    // Getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getHp() { return hp; }
    public String getName() { return name; }
    public int getCurrentFrame() { return currentFrame; }
}