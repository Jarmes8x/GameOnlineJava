import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.imageio.ImageIO;

public class Player {
    private String name;
    private int x, y, hp;

    // sprite animation
    private BufferedImage[] walkFrames; 
    private int currentFrame = 0;
    private int animationCounter = 0;
    private final int ANIMATION_SPEED = 10;
    private final int FRAME_COUNT = 8; // 8 เฟรม (4 ทิศ x 2 เฟรม)

    // Unused variables kept for structure consistency
    private int run = 0; 
    private Map<String,BufferedImage[]> direction;
    private String rundefault = "down"; 
    private String Flipfault ="right";
    
    // movement control
    private int speed = 5;
    private boolean movingLeft = false;
    private boolean movingRight = false;
    private boolean movingUp = false;
    private boolean movingDown = false;

    // local/remote
    private boolean isLocalPlayer = false;

    // ทิศปัจจุบัน
    private enum Direction { LEFT, RIGHT, UP, DOWN, IDLE }
    private Direction facing = Direction.DOWN;

    // scale
    private int drawWidth = 64;
    private int drawHeight = 64;

    // smooth interpolation
    private int targetX, targetY;
    private float smoothX, smoothY;
    private final float LERP_SPEED = 0.3f;

    // ✅ ระบบดาบ
    private boolean hasSword = false;

    // ✅ FRAME_FILENAMES: กำหนด Index เพื่อให้ draw() เข้าถึงได้ง่าย
    private static final String[] FRAME_FILENAMES = {
        "boy_down_1.png", "boy_down_2.png",  // Index 0 (Idle), 1 (Walk)
        "boy_left_1.png", "boy_left_2.png",  // Index 2 (Idle), 3 (Walk)
        "boy_right_1.png", "boy_right_2.png", // Index 4 (Idle), 5 (Walk)
        "boy_up_1.png", "boy_up_2.png"      // Index 6 (Idle), 7 (Walk)
    };

    public Player(String name, String spriteBasePath) {
        this(name, spriteBasePath, false);
    }

    public Player(String name, String spriteBasePath, boolean isLocalPlayer) {
        this.name = name;
        this.x = 100;
        this.y = 400;
        this.hp = 100;
        this.isLocalPlayer = isLocalPlayer;

        this.targetX = this.x;
        this.targetY = this.y;
        this.smoothX = this.x;
        this.smoothY = this.y;

        loadFrames(spriteBasePath);
    }

    private void loadFrames(String basePath) {
        try {
            // ✅ ใช้ Array ขนาด 8 (FRAME_COUNT)
            walkFrames = new BufferedImage[FRAME_COUNT];
            
            // ✅ โหลด 8 ไฟล์ตามชื่อใหม่
            for (int i = 0; i < FRAME_COUNT; i++) {
                String file = basePath + FRAME_FILENAMES[i];
                // ใช้ Player.class เพื่อให้แน่ใจว่าโหลดจาก root ของ Classpath ได้
                var stream = Player.class.getResourceAsStream(file); 
                
                if (stream != null) {
                    walkFrames[i] = ImageIO.read(stream);
                    System.out.println("✅ Loaded: " + file);
                } else {
                    walkFrames[i] = null; 
                    // แสดง Path เต็มที่พยายามค้นหาเพื่อช่วย Debug
                    System.err.println("❌ Cannot find: " + file);
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading frames");
            e.printStackTrace();
        }
    }

    // sync จาก server
    public void syncFromServer(int x, int y, int hp, boolean hasSword) {
        this.hp = hp;
        this.hasSword = hasSword;
        if (!isLocalPlayer) {
            this.targetX = x;
            this.targetY = y;
        }
    }

    // update movement
    public void updateMovement(int screenWidth, int screenHeight) {
        if (!isLocalPlayer) return;

        if (movingLeft) {
            x -= speed;
            facing = Direction.LEFT;
        }
        if (movingRight) {
            x += speed;
            facing = Direction.RIGHT;
        }
        if (movingUp) {
            y -= speed;
            facing = Direction.UP;
        }
        if (movingDown) {
            x += speed; // NOTE: การเคลื่อนที่แนวตั้งควรเปลี่ยนแค่ y
            facing = Direction.DOWN;
        }

        smoothX = x;
        smoothY = y;
    }

    // clamp
    public void clampToGround(int groundTopY, int groundBottomY, int screenWidth) {
        if (x < 0) x = 0;
        if (x + drawWidth > screenWidth) x = screenWidth - drawWidth;

        if (y < groundTopY) y = groundTopY;
        if (y + drawHeight > groundBottomY) y = groundBottomY - drawHeight;
    }

    // update animation
    public void updateAnimation() {
        if (!isLocalPlayer) {
            smoothX += (targetX - smoothX) * LERP_SPEED;
            smoothY += (targetY - smoothY) * LERP_SPEED;
            this.x = Math.round(smoothX);
            this.y = Math.round(smoothY);
        }

        if (isMoving()) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
                // วนเฟรมไปเรื่อยๆ 
                currentFrame++;
            }
        } else {
            animationCounter = 0;
            currentFrame = 0; // เฟรมยืน
        }
    }

    // movement flags
    public void setMovingLeft(boolean moving) { movingLeft = moving; if (moving) facing = Direction.LEFT; }
    public void setMovingRight(boolean moving) { movingRight = moving; if (moving) facing = Direction.RIGHT; }
    public void setMovingUp(boolean moving) { movingUp = moving; if (moving) facing = Direction.UP; }
    public void setMovingDown(boolean moving) { movingDown = moving; if (moving) facing = Direction.DOWN; }

    public boolean isMoving() {
        return movingLeft || movingRight || movingUp || movingDown;
    }

    public String getMovementData() {
        StringBuilder sb = new StringBuilder();
        if (movingLeft) sb.append("L");
        if (movingRight) sb.append("R");
        if (movingUp) sb.append("U");
        if (movingDown) sb.append("D");
        return sb.toString();
    }

    // draw
    public void draw(Graphics g) {
        BufferedImage frame = null;
        
        // 0 = เฟรมยืน (Index คู่), 1 = เฟรมเดิน (Index คี่)
        int walkFrameIndex = (currentFrame % 2); 

        switch (facing) {
            case LEFT:
                // Base Index 2: Index 2 (Idle) หรือ 3 (Walk)
                if (isMoving()) { frame = walkFrames[2 + walkFrameIndex]; } else { frame = walkFrames[2]; }
                break;
            case RIGHT:
                // Base Index 4: Index 4 (Idle) หรือ 5 (Walk)
                if (isMoving()) { frame = walkFrames[4 + walkFrameIndex]; } else { frame = walkFrames[4]; }
                break;
            case DOWN:
                // Base Index 0: Index 0 (Idle) หรือ 1 (Walk)
                if (isMoving()) { frame = walkFrames[0 + walkFrameIndex]; } else { frame = walkFrames[0]; }
                break;
            case UP:
                // Base Index 6: Index 6 (Idle) หรือ 7 (Walk)
                if (isMoving()) { frame = walkFrames[6 + walkFrameIndex]; } else { frame = walkFrames[6]; }
                break;
            case IDLE:
                frame = walkFrames[0]; // เฟรมยืนลง (Index 0)
                break;
        }

        if (frame != null) {
            g.drawImage(frame, x, y, drawWidth, drawHeight, null);
        } else {
            // วาดสี่เหลี่ยมสีแดงถ้าโหลดไม่ได้
            g.setColor(isLocalPlayer ? Color.GREEN : Color.RED); 
            g.fillRect(x, y, drawWidth, drawHeight);
            System.out.println("DEBUG: Frame is null. Check image loading logs (❌ Cannot find...).");
        }

        // ✅ วาดดาบในมือ
        if (hasSword) {
            g.setColor(new Color(255, 215, 0));
            int swordX = 0, swordY = 0;
            switch (facing) {
                case RIGHT -> { swordX = x + drawWidth; swordY = y + drawHeight / 2; }
                case LEFT -> { swordX = x - 25; swordY = y + drawHeight / 2; }
                case UP -> { swordX = x + drawWidth / 2; swordY = y - 25; }
                case DOWN -> { swordX = x + drawWidth / 2; swordY = y + drawHeight; }
            }
            g.fillRect(swordX, swordY, 5, 25);
            
            // ปลายดาบ
            g.setColor(Color.ORANGE);
            g.fillRect(swordX, swordY, 5, 8);
        }

        // HP bar
        g.setColor(Color.BLACK);
        g.fillRect(x - 2, y - 12, 104, 9);
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x, y - 10, 100, 5);
        g.setColor(hp > 30 ? Color.GREEN : (hp > 15 ? Color.YELLOW : Color.RED));
        g.fillRect(x, y - 10, hp, 5);

        // name
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int nameWidth = fm.stringWidth(name);
        g.drawString(name, x + (drawWidth - nameWidth) / 2, y - 15);
    }

    // ✅ sword methods
    public void pickupSword() {
        hasSword = true;
    }

    public boolean hasSword() {
        return hasSword;
    }

    // getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getHp() { return hp; }
    public String getName() { return name; }
}
