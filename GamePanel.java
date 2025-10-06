import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

public class GamePanel extends JPanel {
    private Image background;
    private JButton backButton;
    private Client client;

    public GamePanel() {
        // โหลดรูป background.png (จาก assets)
        background = new ImageIcon("assets/background.png").getImage();
        setPreferredSize(new Dimension(800, 600)); // ขนาดหน้าจอเกม
        setLayout(null); // ใช้ absolute positioning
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
                client.backToMainMenu();
            }
        });
        
        add(backButton);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // วาด background ให้เต็ม panel
        g.drawImage(background, 0, 0, getWidth(), getHeight(), this);
    }

    // Method สำหรับรับข้อมูลจาก Server
    public void processServerMessage(String message) {
        if (message.startsWith("STATE")) {
            // ประมวลผลข้อมูลสถานะจาก server
            // ตัวอย่าง: STATE:player1_x:100:player1_y:200:player2_x:300:player2_y:400
            
            String[] parts = message.split(":");
            
            // TODO: แยกข้อมูลตำแหน่งผู้เล่นและอัพเดทค่า
            // เช่น อัพเดทตำแหน่ง x, y ของผู้เล่นแต่ละคน
            
            // อัพเดทหน้าจอ
            repaint();
        }
    }
}