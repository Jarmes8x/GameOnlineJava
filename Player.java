import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Map;
import javax.imageio.ImageIO;

public class Player {
    private String name;
    private int x, y, hp;

    // sprite animation
    private BufferedImage[][] walkFrames; // เพิ่มเก็บภาพ [4 ทิศทาง][1 ทิศมี 2รูป (เฟรม)]
     private BufferedImage[] startAnimetion; // เพิ่มเก็บภาพเริ่มต้น
     private int startAnimetions = 0; // เฟรมเริ่มต้น
    private int currentFrame = 0;          // เฟรมปัจจุบัน
    private int animationCounter = 0;
    private final int ANIMATION_SPEED = 6;
    private final int FRAME_COUNT = 2;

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

    // size
    private int width = 48;
    private int height = 48;

    // sprite sheet info
    private int spriteWidth = 16;
    private int spriteHeight = 16;

    // smooth interpolation (for remote players)
    private int targetX, targetY;
    private float smoothX, smoothY;
    private final float LERP_SPEED = 0.3f;

    // local/remote
    private boolean isLocalPlayer = false;

    // facing direction
    //private boolean facingLeft = false;

    public Player(String name, String spritePath) {
        this(name, spritePath, false);
    }

    public Player(String name, String spritePath, boolean isLocalPlayer) {
        this.name = name;
        this.x = 100;
        this.y = 400;
        this.hp = 100;
        this.isLocalPlayer = isLocalPlayer;

        this.targetX = this.x;
        this.targetY = this.y;
        this.smoothX = this.x;
        this.smoothY = this.y;

        loadSpriteSheet(spritePath);
    }

/* */    private void loadSpriteSheet(String path) {

        
         BufferedImage[] frames = new BufferedImage[FRAME_COUNT];

        String [] prefix ={"boy_down_","boy_up_","boy_left_","boy_right_"};
       
        walkFrames = new BufferedImage[4][FRAME_COUNT];

        for (int j=0;j<4;j++){

       for (int i=0;i<FRAME_COUNT;i++){

        String fullPath = path + prefix[j] + (i + 1) + ".png";
        try {
             walkFrames[j][i] = ImageIO.read(new File(fullPath)); 
               if (this.spriteWidth == 16) {
                    this.spriteWidth = walkFrames[j][i].getWidth();
                    this.spriteHeight = walkFrames[j][i].getHeight();
                }
        } catch (Exception e) {
        }
          
       
            }
    }
       
       /*  try {
            var stream = getClass().getResourceAsStream(path);
            if (stream == null) {
                System.err.println("Cannot find sprite: " + path);
                walkFrames = new BufferedImage[FRAME_COUNT];
                return;
            }
            BufferedImage spriteSheet = ImageIO.read(stream);
            walkFrames = new BufferedImage[FRAME_COUNT];

            int frameWidth = spriteSheet.getWidth() / FRAME_COUNT;
            int frameHeight = spriteSheet.getHeight();

            for (int i = 0; i < FRAME_COUNT; i++) {
                walkFrames[i] = spriteSheet.getSubimage(i * frameWidth, 0, frameWidth, frameHeight);
            }
            System.out.println("Loaded sprite: " + path);
        } catch (Exception e) {
            System.err.println("Error loading sprite: " + path);
            walkFrames = new BufferedImage[FRAME_COUNT];
        }*/
    }
    // sync จาก server (remote เท่านั้น)
    public void syncFromServer(int x, int y, int hp) {
        this.hp = hp;
        if (!isLocalPlayer) { // local ไม่ต้อง override
            this.targetX = x;
            this.targetY = y;
        }
    }

    // update movement (local เท่านั้น)
    public void updateMovement(int screenWidth, int screenHeight) {
        if (!isLocalPlayer) return;

        boolean isCurrentlyMoving = isMoving();

        if (movingLeft) {
            x -= speed;
          //  facingLeft = true;
          Flipfault = "left";
          run = 3;
            
        }
        if (movingRight) {
            x += speed;
            //facingLeft = false;
            Flipfault = "right";
            run = 3;
          
        }
        if (movingUp) {
            y -= speed;
            run = 1;
        
        }
        if (movingDown) {
            y += speed;
            run = 0;
         
        }

        // bound inside screen
        x = Math.max(0, Math.min(x, screenWidth - width));
        y = Math.max(200, Math.min(y, 500 - height));

        smoothX = x;
        smoothY = y;
        
           this.startAnimetion = walkFrames[run];
           
// update animation frame
             if (isCurrentlyMoving) {
            animationCounter++;
            if (animationCounter >= ANIMATION_SPEED) {
                animationCounter = 0;
            
              startAnimetions = (startAnimetions + 1) % FRAME_COUNT;
            }
        } else {
            // ถ้าหยุดเดิน ให้หยุดที่เฟรม 0
            animationCounter = 0;
            startAnimetions = 0;
        }
        
    }

    // update animation (local + remote)
    public void updateAnimation() {
        if (!isLocalPlayer) {
            // remote player interpolate
            smoothX += (targetX - smoothX) * LERP_SPEED;
            smoothY += (targetY - smoothY) * LERP_SPEED;
            this.x = Math.round(smoothX);
            this.y = Math.round(smoothY);
        }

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

    // movement flags
    public void setMovingLeft(boolean moving) {
        movingLeft = moving;
       if (moving && isLocalPlayer) movingLeft = true;
    }
    public void setMovingRight(boolean moving) {
        movingRight = moving;
        if (moving && isLocalPlayer) movingRight = true;
    }
    public void setMovingUp(boolean moving) { movingUp = moving; }
    public void setMovingDown(boolean moving) { movingDown = moving; }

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

    public void draw(Graphics g) {
      /*   if (walkFrames != null && walkFrames[currentFrame] != null) {
            if (facingLeft) {
                g.drawImage(walkFrames[currentFrame],
                        x + width, y, -width, height, null);
            } else {
                g.drawImage(walkFrames[currentFrame],
                        x, y, width, height, null);
            }
        } else {
            g.setColor(isLocalPlayer ? Color.GREEN : Color.BLUE);
            g.fillRect(x, y, width, height);
        }*/
     // ของถาพปัจจุบัน   
        int scale = 3;
        
        this.width =spriteHeight * scale;
        this.height = spriteHeight * scale;

         // วาดตัวละครด้วย animation
        if (startAnimetion  != null && startAnimetions < startAnimetion.length && startAnimetion[startAnimetions] != null) {

            // Logic การ Flip ภาพ: ใช้ Direction "left" เท่านั้น
            if ( Flipfault.equals("left")) {
                // Flip horizontal
                g.drawImage(startAnimetion[startAnimetions],
                        x + width, y ,-width,height,null);
            } else {
                // วาดปกติ
                g.drawImage(startAnimetion[startAnimetions],
                        x, y,width,height,null);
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
        g.drawString(name, x + (width - nameWidth) / 2, y - 15);
        }
    }

    // getters
    public int getX() { return x; }
    public int getY() { return y; }
    public int getHp() { return hp; }
    public String getName() { return name; }
}
