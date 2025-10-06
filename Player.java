import java.awt.*;
import javax.swing.*;

public class Player {
    public String name;
    public int x, y, hp;
    private Image sprite;

    public Player(String name, String spritePath) {
        this.name = name;
        this.sprite = new ImageIcon(spritePath).getImage();
    }

    public void update(int x, int y, int hp) {
        this.x = x;
        this.y = y;
        this.hp = hp;
    }

    public void draw(Graphics g) {
        g.drawImage(sprite, x, y, 64, 64, null);
        g.setColor(Color.RED);
        g.fillRect(x, y - 10, hp, 5);
    }
}
