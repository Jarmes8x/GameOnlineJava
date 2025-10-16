import java.io.*;
import java.net.*;
import java.util.Random;
import javax.swing.*;

public class Client extends JFrame {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private GamePanel gamePanel;
    private MainMenuPanel mainMenuPanel;
    private Thread receiverThread;
    private String playerName;

    public Client() {
        setTitle("PvP Fighting Game");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        mainMenuPanel = new MainMenuPanel(this);
        add(mainMenuPanel);

        setLocationRelativeTo(null);
        setVisible(true);
    }

    public void connectToServer(String name) {
        this.playerName = name;
        try {
            System.out.println("Connecting to server...");
            socket = new Socket("localhost", 12345);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("Connected! Sending name: " + name);
            out.println(name);

            remove(mainMenuPanel);
            gamePanel = new GamePanel();
            gamePanel.setClient(this);
            
           //สุ่มชุดตัวละคร
            Random random=new Random();
 /* */      int Number = random.nextInt(3) + 1; 
             String PathIm = "/assets/boy" + Number + "/" ;
            
             //ส่งPath ตัวละครไปที่ GamePanel
            gamePanel.setLocalPlayer(name,PathIm) ;

            // สร้างตัวละครของเรา 
            //gamePanel.setLocalPlayer(name, "assets/player/1.png");
            //assets/boy1/boy_dowe.png
            //gamePanel.setLocalPlayer(name, "/assets/player"); // ✅ base path
            add(gamePanel);
            revalidate();
            repaint();

            setTitle("PvP Client - " + name);

            receiverThread = new Thread(() -> {
                try {
                    String msg;
                    while ((msg = in.readLine()) != null) {
                        if (msg.startsWith("STATE")) {
                            final String message = msg;
                            SwingUtilities.invokeLater(() -> {
                                gamePanel.processServerMessage(message);
                            });
                        }
                    }
                } catch (IOException e) {
                    System.out.println("Receiver stopped: " + e.getMessage());
                }
            }, "ReceiverThread");
            receiverThread.start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this,
                    "Cannot connect to server!\nPlease make sure the server is running.",
                    "Connection Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    public void sendMessage(String message) {
        if (out != null && !socket.isClosed()) {
            out.println(message);
        }
    }

    public void backToMainMenu() {
        try {
            System.out.println("Disconnecting...");
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            if (receiverThread != null && receiverThread.isAlive()) {
                receiverThread.interrupt();
                receiverThread.join(500);
            }
        } catch (Exception e) {
            System.err.println("Error while disconnecting: " + e.getMessage());
        }

        remove(gamePanel);
        mainMenuPanel = new MainMenuPanel(this);
        add(mainMenuPanel);
        setTitle("PvP Fighting Game");
        revalidate();
        repaint();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Client::new);
    }
}
