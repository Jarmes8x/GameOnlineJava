import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public class Player {
    private String name;
    private int x, y, hp;
    private BufferedImage[] walkFrames;
    private int currentFrame = 0;
    private int animationCounter = 0;
    private static final int ANIMATION_SPEED = 10;
    private static final int FRAME_COUNT = 8;
    private int speed = 5;
    private boolean movingLeft, movingRight, movingUp, movingDown;
    private final boolean isLocalPlayer;
    private enum Direction { LEFT, RIGHT, UP, DOWN, IDLE }
    private Direction facing = Direction.DOWN;
    private int drawWidth = 64, drawHeight = 64;
    private int targetX, targetY;
    private float smoothX, smoothY;
    private static final float LERP_SPEED = 0.3f;
    private boolean hasSword = false;
    private boolean isAlive = true;
    private boolean isReady = false;

    private static final String[] FRAME_FILENAMES = {
            "boy_down_1.png", "boy_down_2.png",
            "boy_left_1.png", "boy_left_2.png",
            "boy_right_1.png", "boy_right_2.png",
            "boy_up_1.png", "boy_up_2.png"
    };

    public Player(String name, String spriteBasePath, boolean isLocalPlayer) {
        this.name = name;
        this.x = 100; this.y = 400; this.hp = 100;
        this.isLocalPlayer = isLocalPlayer;
        this.targetX = x; this.targetY = y; this.smoothX = x; this.smoothY = y;
        loadFrames(spriteBasePath);
    }

    private void loadFrames(String basePath) {
        try {
            walkFrames = new BufferedImage[FRAME_COUNT];
            for (int i = 0; i < FRAME_COUNT; i++) {
                String file = basePath + FRAME_FILENAMES[i];
                var stream = Player.class.getResourceAsStream(file);
                if (stream != null) {
                    walkFrames[i] = ImageIO.read(stream);
                } else {
                    walkFrames[i] = null;
                    System.err.println("❌ Missing sprite: " + file);
                }
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading sprites from path: " + basePath);
            e.printStackTrace();
        }
    }

    public void syncFromServer(int x, int y, int hp, boolean hasSword, boolean isAlive, boolean isReady) {
        this.hp = hp;
        this.hasSword = hasSword;
        this.isAlive = isAlive;
        this.isReady = isReady;
        if (!isLocalPlayer) {
            this.targetX = x;
            this.targetY = y;
        }
    }

    public void updateMovement(int screenWidth, int screenHeight) {
        if (!isLocalPlayer || !isAlive) return;
        if (movingLeft)  { x -= speed; facing = Direction.LEFT; }
        if (movingRight) { x += speed; facing = Direction.RIGHT; }
        if (movingUp)    { y -= speed; facing = Direction.UP; }
        if (movingDown)  { y += speed; facing = Direction.DOWN; }
        smoothX = x; smoothY = y;
    }

    public void clampToGround(int groundTopY, int groundBottomY, int screenWidth) {
        if (x < 0) x = 0;
        if (x + drawWidth > screenWidth) x = screenWidth - drawWidth;
        if (y < groundTopY) y = groundTopY;
        if (y + drawHeight > groundBottomY) y = groundBottomY - drawHeight;
    }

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
                currentFrame = (currentFrame + 1) % 2;
            }
        } else {
            animationCounter = 0;
            currentFrame = 0;
        }
    }
    
    public void draw(Graphics g) {
        if (!isAlive) return;

        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);

        BufferedImage frame = null;
        int idx = currentFrame;
        switch (facing) {
            case LEFT  -> frame = (isMoving() ? walkFrames[2 + idx] : walkFrames[2]);
            case RIGHT -> frame = (isMoving() ? walkFrames[4 + idx] : walkFrames[4]);
            case DOWN  -> frame = (isMoving() ? walkFrames[0 + idx] : walkFrames[0]);
            case UP    -> frame = (isMoving() ? walkFrames[6 + idx] : walkFrames[6]);
            default    -> frame = walkFrames[0];
        }

        if (frame != null) {
            g2d.drawImage(frame, x, y, drawWidth, drawHeight, null);
        } else {
            g.setColor(isLocalPlayer ? Color.GREEN : Color.RED);
            g.fillRect(x, y, drawWidth, drawHeight);
        }
        g2d.dispose();

        if (hasSword) {
            g.setColor(new Color(255, 215, 0));
            int sx=0, sy=0;
            switch (facing) {
                case RIGHT -> { sx = x + drawWidth;   sy = y + drawHeight/2; }
                case LEFT  -> { sx = x - 5;           sy = y + drawHeight/2; }
                case UP    -> { sx = x + drawWidth/2; sy = y - 5; }
                case DOWN  -> { sx = x + drawWidth/2; sy = y + drawHeight; }
            }
            g.fillRect(sx, sy, 5, 25);
            g.setColor(Color.ORANGE);
            g.fillRect(sx, sy, 5, 8);
        }

        g.setColor(Color.BLACK);
        g.fillRect(x, y - 12, drawWidth, 9);
        g.setColor(Color.DARK_GRAY);
        g.fillRect(x + 2, y - 10, drawWidth - 4, 5);
        g.setColor(hp > 30 ? Color.GREEN : (hp > 15 ? Color.YELLOW : Color.RED));
        int hpBarWidth = (int) ((drawWidth - 4) * (hp / 100.0));
        g.fillRect(x + 2, y - 10, Math.max(0, hpBarWidth), 5);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(name);
        g.drawString(name, x + (drawWidth - w)/2, y - 15);
    }

    public boolean isMoving() { return movingLeft || movingRight || movingUp || movingDown; }
    public boolean isAlive() { return isAlive; }
    public boolean isReady() { return isReady; }
    public void setMovingLeft(boolean v)  { movingLeft  = v; if (v) facing = Direction.LEFT; }
    public void setMovingRight(boolean v) { movingRight = v; if (v) facing = Direction.RIGHT; }
    public void setMovingUp(boolean v)    { movingUp    = v; if (v) facing = Direction.UP; }
    public void setMovingDown(boolean v)  { movingDown  = v; if (v) facing = Direction.DOWN; }
    public boolean hasSword() { return hasSword; }
    public int getX() { return x; }
    public int getY() { return y; }
    public String getName() { return name; }
}