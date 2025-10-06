import javax.swing.*;
import java.io.*;
import java.net.*;

public class Client extends JFrame {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private GamePanel gamePanel;
    private MainMenuPanel mainMenuPanel;
    private Thread receiverThread;

    public Client() {
        setTitle("PvP Fighting Game");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        // แสดงหน้า Main Menu ก่อน
        mainMenuPanel = new MainMenuPanel(this);
        add(mainMenuPanel);

        setLocationRelativeTo(null); // วางหน้าต่างกลางจอ
        setVisible(true);
    }

    public void connectToServer(String name) {
        try {
            System.out.println("Connecting to server...");
            socket = new Socket("localhost", 12345);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("Connected! Sending name: " + name);
            out.println(name); // ส่งชื่อไป server
            System.out.println("Name sent to server");

            // เปลี่ยนจาก MainMenu ไป GamePanel
            remove(mainMenuPanel);
            gamePanel = new GamePanel();
            gamePanel.setClient(this); // ส่ง reference ของ Client ไปให้ GamePanel
            add(gamePanel);
            revalidate();
            repaint();

            setTitle("PvP Client - " + name);

            // Thread สำหรับรับข้อมูลจาก Server
            receiverThread = new Thread(() -> {
                try {
                    String msg;
                    while ((msg = in.readLine()) != null) {
                        System.out.println("Received from server: " + msg);
                        if (msg.startsWith("STATE")) {
                            final String message = msg;
                            SwingUtilities.invokeLater(() -> {
                                gamePanel.processServerMessage(message);
                            });
                        }
                    }
                } catch (SocketException e) {
                    // Socket ถูกปิดแล้ว - ไม่ต้องแสดง error
                    System.out.println("Socket closed - stopping receiver thread");
                } catch (IOException e) {
                    if (!socket.isClosed()) {
                        e.printStackTrace();
                    }
                }
            });
            receiverThread.start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, 
                "Cannot connect to server!\nPlease make sure the server is running.", 
                "Connection Error", 
                JOptionPane.ERROR_MESSAGE);
        }
    }

    public void backToMainMenu() {
        // ตัดการเชื่อมต่อกับ server
        try {
            System.out.println("Disconnecting from server...");
            
            if (out != null) {
                out.close();
            }
            if (in != null) {
                in.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            
            // รอให้ receiver thread หยุดทำงาน
            if (receiverThread != null && receiverThread.isAlive()) {
                receiverThread.interrupt();
                try {
                    receiverThread.join(1000); // รอสูงสุด 1 วินาที
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            
            System.out.println("Disconnected from server");
        } catch (IOException e) {
            System.err.println("Error while disconnecting: " + e.getMessage());
        }

        // กลับไปหน้า Main Menu
        remove(gamePanel);
        mainMenuPanel = new MainMenuPanel(this);
        add(mainMenuPanel);
        setTitle("PvP Fighting Game");
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Client());
    }
}