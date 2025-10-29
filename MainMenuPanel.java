import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class MainMenuPanel extends JPanel {
    private Image background;
    private final Client client;

    public MainMenuPanel(Client client) {
        this.client = client;
        setLayout(null);
        setPreferredSize(new Dimension(800, 600));

        try {
            // ===== FIXED ===== เพิ่ม /assets/ เข้าไปใน path
            background = new ImageIcon(getClass().getResource("/assets/pixel-art.png")).getImage();
        } catch (Exception e) {
            System.err.println("MainMenu background not found.");
            // ตั้งค่าสีพื้นหลังสำรองหากหารูปไม่เจอ
            setBackground(Color.GRAY);
        }

        JButton join = styled("JOIN");
        join.setBounds(325, 220, 150, 40);
        JButton set  = styled("How to Play");
        set.setBounds(325, 270, 150, 40);
        JButton cred = styled("Credit");
        cred.setBounds(325, 320, 150, 40);

        join.addActionListener(e -> onJoin());
        set.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "How to Play\n\n" +
                "1. Select your fighter (Cannot be the same as others).\n" +
                "2. Controls: [WASD] to Move, [Left-Click] to Attack.\n" +
                "3. You must pick up a sword to be able to attack.\n" +
                "4. The last player standing wins!",
                "How to Play",
                JOptionPane.INFORMATION_MESSAGE));
        cred.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "PvP Fighting Game\n\nDeveloped by: ธนัท แจ่มใส  , รพีภัทร รูปสะอาด , ปริชญา อุ่นเวียง \nVersion: 1.0\n\n© 2025",
                "Credits", JOptionPane.INFORMATION_MESSAGE));

        add(join); add(set); add(cred);
    }

    private JButton styled(String t) {
        JButton b = new JButton(t);
        b.setFont(new Font("Arial", Font.BOLD, 18));
        b.setBackground(Color.WHITE);
        b.setForeground(Color.BLACK);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createLineBorder(Color.BLACK, 2));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setBackground(Color.LIGHT_GRAY); }
            @Override public void mouseExited (MouseEvent e) { b.setBackground(Color.WHITE); }
        });
        return b;
    }

    private void onJoin() {
        String name = JOptionPane.showInputDialog(this, "Enter your fighter name:");
        if (name != null && !name.trim().isEmpty()) {
            client.showCharacterSelection(name.trim());
        }
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background != null) {
            g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        }
    }
}