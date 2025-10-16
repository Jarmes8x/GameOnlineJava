import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Map;
import javax.imageio.ImageIO;

public class Player {
    private String name;
    private int x, y, hp;

    // sprite animation
    private BufferedImage[] walkFrames; // เพิ่มเก็บภาพ [4 ทิศทาง][1 ทิศมี 2รูป (เฟรม)]
    private int currentFrame = 0;          // เฟรมปัจจุบัน
    private int animationCounter = 0;
    private final int ANIMATION_SPEED = 10;
    private final int FRAME_COUNT = 8;

 /* */ private int run = 0;  // บอกทิศทาง 0=down,1=left,2=right,3=up
    private Map<String,BufferedImage[]> direction; // เพิ่มเก็บภาพทิศทาง
     private String rundefault = "down"; // ค่าเริ่มต้นทิศทาง
     private String   Flipfault ="right"; //ค่าเริ่มต้นกลับภาพ 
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

     private static final String[] FRAME_FILENAMES = {
        "boy_down_1.png", "boy_down_2.png",  // Index 0, 1
        "boy_left_1.png", "boy_left_2.png",  // Index 2, 3
        "boy_right_1.png", "boy_right_2.png", // Index 4, 5
        "boy_up_1.png", "boy_up_2.png"      // Index 6, 7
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
             walkFrames = new BufferedImage[FRAME_COUNT];
            // ✅ เปลี่ยนการวนลูปให้โหลดตามชื่อไฟล์และเก็บตาม Index ที่กำหนดไว้
            for (int i = 0; i < FRAME_COUNT; i++) {
                String file = basePath + FRAME_FILENAMES[i];
                var stream = Player.class.getResourceAsStream(file);
                if (stream != null) {
                    walkFrames[i] = ImageIO.read(stream);
                    System.out.println("✅ Loaded: " + file);
                } else {
                    walkFrames[i] = null; // เก็บเป็น null ถ้าโหลดไม่ได้
                    System.err.println("❌ Cannot find: " + file);
                }
            } walkFrames = new BufferedImage[6];
            for (int i = 0; i < 6; i++) {
                String file = basePath + "/" + (i + 1) + ".png";
                var stream = getClass().getResourceAsStream(file);
                if (stream != null) {
                    walkFrames[i] = ImageIO.read(stream);
                    System.out.println("✅ Loaded: " + file);
                } else {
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

        boolean isCurrentlyMoving = isMoving();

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
            y += speed;
            facing = Direction.DOWN;
        }

        smoothX = x;
        smoothY = y;
        
         
           
// update animation frame
          /*   if (isCurrentlyMoving) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
            
              startAnimetions = (startAnimetions + 1) % walkFrames.length; // วนลูปเฟรม
                currentFrame = startAnimetions; 
            }
        } else {
            // ถ้าหยุดเดิน ให้หยุดที่เฟรม 0
            animationCounter = 0;
            startAnimetions = 0;
        }*/
        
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
                currentFrame++;
            }
        } else {
            animationCounter = 0;
            currentFrame = 0;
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

        switch (facing) {
            case LEFT:
                if (isMoving()) {
                    frame = (currentFrame % 2 == 0) ? walkFrames[2] : walkFrames[5];
                } else {
                    frame = walkFrames[2];
                }
                break;
            case RIGHT:
                if (isMoving()) {
                    frame = (currentFrame % 2 == 0) ? walkFrames[3] : walkFrames[1];
                } else {
                    frame = walkFrames[3];
                }
                break;
            case DOWN:
                if (isMoving()) {
                    frame = (currentFrame % 2 == 0) ? walkFrames[0] : walkFrames[1];
                } else {
                    frame = walkFrames[0];
                }
                break;
            case UP:
                if (isMoving()) {
                    frame = walkFrames[4];
                } else {
                    frame = walkFrames[4];
                }
                break;
            case IDLE:
                frame = walkFrames[0];
                break;
        }

        if (frame != null) {
            g.drawImage(frame, x, y, drawWidth, drawHeight, null);
        } else {
            g.setColor(isLocalPlayer ? Color.GREEN : Color.BLUE);
            g.fillRect(x, y, drawWidth, drawHeight);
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