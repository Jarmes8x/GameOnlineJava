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
    private final int ANIMATION_SPEED = 6; // ลดลงให้เดินเร็วขึ้น
    private final int FRAME_COUNT = 6;
    
    // ตัวแปรสำหรับควบคุมการเคลื่อนที่
    private int speed = 5;
    private boolean movingLeft = false;
    private boolean movingRight = false;
    private boolean movingUp = false;
    private boolean movingDown = false;
    
    // ขนาดของ player
    private int width = 48;
    private int height = 48;
    
    // **NEW: Smooth interpolation สำหรับ other players**
    private int targetX, targetY; // ตำแหน่งเป้าหมายจาก server
    private float smoothX, smoothY; // ตำแหน่งจริงที่แสดง (smooth)
    private final float LERP_SPEED = 0.3f; // ความเร็วในการ interpolate (0.0-1.0)
    
    // **NEW: ระบุว่าเป็น local player หรือไม่**
    private boolean isLocalPlayer = false;
    
    // **NEW: เก็บทิศทางที่หันหน้า**
    private boolean facingLeft = false;

    public Player(String name, String spritePath) {
        this(name, spritePath, false);
    }
    
    public Player(String name, String spritePath, boolean isLocalPlayer) {
        this.name = name;
        this.x = 100;
        this.y = 400;
        this.hp = 100;
        this.isLocalPlayer = isLocalPlayer;
        
        // Initialize smooth position
        this.targetX = this.x;
        this.targetY = this.y;
        this.smoothX = this.x;
        this.smoothY = this.y;
        
        loadSpriteSheet(spritePath);
    }
    
    private void loadSpriteSheet(String path) {
        try {
            spriteSheet = ImageIO.read(new File(path));
            walkFrames = new BufferedImage[FRAME_COUNT];
            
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
            walkFrames = new BufferedImage[FRAME_COUNT];
        }
    }

    // **NEW: Method สำหรับ sync จาก server (สำหรับทุกคน)**
    public void syncFromServer(int x, int y, int hp) {
        this.hp = hp;
        
        if (isLocalPlayer) {
            // Local player: ใช้ตำแหน่งจาก server โดยตรง (server reconciliation)
            this.x = x;
            this.y = y;
            this.smoothX = x;
            this.smoothY = y;
        } else {
            // Other players: ใช้ interpolation เพื่อให้เคลื่อนที่ smooth
            this.targetX = x;
            this.targetY = y;
            
            // ตรวจสอบทิศทางการเคลื่อนที่
            if (x < this.x - 2) {
                facingLeft = true;
                movingLeft = true;
                movingRight = false;
            } else if (x > this.x + 2) {
                facingLeft = false;
                movingRight = true;
                movingLeft = false;
            } else {
                movingLeft = false;
                movingRight = false;
            }
            
            if (y < this.y - 2) {
                movingUp = true;
                movingDown = false;
            } else if (y > this.y + 2) {
                movingDown = true;
                movingUp = false;
            } else {
                movingUp = false;
                movingDown = false;
            }
        }
    }
    
    // **NEW: Method สำหรับอัพเดท animation (เรียกทุกเฟรม)**
    public void updateAnimation() {
        if (!isLocalPlayer) {
            // Smooth interpolation สำหรับ other players
            smoothX += (targetX - smoothX) * LERP_SPEED;
            smoothY += (targetY - smoothY) * LERP_SPEED;
            
            // อัพเดทตำแหน่งจริง
            this.x = Math.round(smoothX);
            this.y = Math.round(smoothY);
        }
        
        // อัพเดท animation frame
        if (isMoving()) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
                currentFrame = (currentFrame + 1) % FRAME_COUNT;
            }
        } else {
            // เมื่อหยุดเดิน ให้แสดง idle frame (frame 0) แต่ยังคงทิศทาง
            animationCounter = 0;
            if (currentFrame != 0) {
                currentFrame = 0; // กลับไป idle frame
            }
            // facingLeft จะถูกเก็บไว้ ไม่รีเซ็ต
        }
    }
    
    // Method เดิม - ใช้สำหรับ update ตำแหน่งโดยตรง
    public void update(int x, int y, int hp) {
        this.x = x;
        this.y = y;
        this.hp = hp;
        this.smoothX = x;
        this.smoothY = y;
    }
    
    // **MODIFIED: ใช้สำหรับ local player เท่านั้น**
    public void updateMovement(int screenWidth, int screenHeight) {
        if (!isLocalPlayer) return;
        
        int oldX = x;
        int oldY = y;
        
        if (movingLeft) {
            x -= speed;
            facingLeft = true;
        }
        if (movingRight) {
            x += speed;
            facingLeft = false;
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
        
        // อัพเดท smooth position
        smoothX = x;
        smoothY = y;
        
        // อัพเดท animation frame
        if (isMoving()) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
                currentFrame = (currentFrame + 1) % FRAME_COUNT;
            }
        } else {
            animationCounter = 0;
            currentFrame = 0;
        }
    }
    
    public void setMovingLeft(boolean moving) {
        this.movingLeft = moving;
        if (moving && isLocalPlayer) facingLeft = true;
    }
    
    public void setMovingRight(boolean moving) {
        this.movingRight = moving;
        if (moving && isLocalPlayer) facingLeft = false;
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
    
    public void setLocalPlayer(boolean local) {
        this.isLocalPlayer = local;
    }

    public void draw(Graphics g) {
        // วาดตัวละครด้วย animation
        if (walkFrames != null && walkFrames[currentFrame] != null) {
            // Flip sprite ตามทิศทางที่หันหน้า (ใช้ facingLeft แทน movingLeft)
            if (facingLeft) {
                g.drawImage(walkFrames[currentFrame], 
                    x + width, y, -width, height, null); // flip horizontal
            } else {
                g.drawImage(walkFrames[currentFrame], 
                    x, y, width, height, null);
            }
        } else {
            // ถ้าไม่มีรูป ใช้สี่เหลี่ยมแทน
            g.setColor(isLocalPlayer ? Color.GREEN : Color.BLUE);
            g.fillRect(x, y, width, height);
        }
        
        // วาด HP bar (พื้นหลังดำ)
        g.setColor(Color.BLACK);
        g.fillRect(x - 2, y - 12, 104, 9);
        
        // วาด HP bar (แดงเป็นพื้นหลัง)
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x, y - 10, 100, 5);
        
        // วาด HP bar (เขียวตาม HP ที่เหลือ)
        g.setColor(hp > 30 ? Color.GREEN : (hp > 15 ? Color.YELLOW : Color.RED));
        g.fillRect(x, y - 10, hp, 5);
        
        // วาดชื่อ
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int nameWidth = fm.stringWidth(name);
        g.drawString(name, x + (width - nameWidth) / 2, y - 15);
        
        // แสดงสถานะ local player (debug)
        if (isLocalPlayer) {
            g.setColor(Color.YELLOW);
            g.fillOval(x + width/2 - 3, y - 25, 6, 6);
        }
    }
    
    // Getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getHp() { return hp; }
    public String getName() { return name; }
    public int getCurrentFrame() { return currentFrame; }
    public boolean isLocalPlayer() { return isLocalPlayer; }
}