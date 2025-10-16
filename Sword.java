import java.awt.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

public class Sword {
    private int x, y;
    private boolean pickedUp = false;
    private BufferedImage swordImage;
    private final int WIDTH = 40;
    private final int HEIGHT = 40;
    private final int PICKUP_RANGE = 50;

    public Sword(int x, int y) {
        this.x = x;
        this.y = y;
        loadSwordImage();
    }

    private void loadSwordImage() {
        try {
            var stream = getClass().getResourceAsStream("/assets/8.png");
            if (stream != null) {
                swordImage = ImageIO.read(stream);
                System.out.println("✅ Loaded sword image");
            } else {
                System.err.println("❌ Cannot find 8.png");
            }
        } catch (Exception e) {
            System.err.println("❌ Error loading sword image");
            e.printStackTrace();
        }
    }

    public void draw(Graphics g) {
        if (!pickedUp) {
            if (swordImage != null) {
                g.drawImage(swordImage, x, y, WIDTH, HEIGHT, null);
            } else {
                // วาดดาบสีทองถ้าไม่มีรูป
                g.setColor(new Color(255, 215, 0));
                int[] xPoints = {x + WIDTH/2, x + WIDTH/2 + 5, x + WIDTH/2, x + WIDTH/2 - 5};
                int[] yPoints = {y, y + HEIGHT - 10, y + HEIGHT, y + HEIGHT - 10};
                g.fillPolygon(xPoints, yPoints, 4);
                
                g.setColor(new Color(139, 69, 19));
                g.fillRect(x + WIDTH/2 - 3, y + HEIGHT - 10, 6, 10);
            }

            // วาดเอฟเฟกต์เรืองแสง
            g.setColor(new Color(255, 255, 0, 100));
            g.fillOval(x - 5, y - 5, WIDTH + 10, HEIGHT + 10);
        }
    }

    public boolean isInRange(int playerX, int playerY) {
        if (pickedUp) return false;
        
        int centerX = x + WIDTH / 2;
        int centerY = y + HEIGHT / 2;
        int playerCenterX = playerX + 32;
        int playerCenterY = playerY + 32;
        
        double distance = Math.sqrt(
            Math.pow(centerX - playerCenterX, 2) + 
            Math.pow(centerY - playerCenterY, 2)
        );
        
        return distance <= PICKUP_RANGE;
    }

    public void pickup() {
        pickedUp = true;
    }

    public boolean isPickedUp() {
        return pickedUp;
    }

    public int getX() { return x; }
    public int getY() { return y; }
}