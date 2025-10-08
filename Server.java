import java.io.*;
import java.net.*;
import java.util.*;

public class Server {
    private static final int PORT = 12345;
    private static Map<String, PlayerState> players = new HashMap<>();
    private static Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Battle Server running on port " + PORT);

        // Thread สำหรับส่งข้อมูล state ไปให้ client ทุกๆ 50ms (20 FPS)
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(50);
                    broadcastState();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }).start();

        while (true) {
            Socket socket = serverSocket.accept();
            new Thread(new ClientHandler(socket)).start();
        }
    }

    private static void broadcastState() {
        if (players.isEmpty()) return;
        
        StringBuilder sb = new StringBuilder("STATE");
        for (Map.Entry<String, PlayerState> entry : players.entrySet()) {
            PlayerState ps = entry.getValue();
            sb.append(":").append(entry.getKey())
              .append(":").append(ps.x)
              .append(":").append(ps.y)
              .append(":").append(ps.hp);
        }
        broadcast(sb.toString());
    }

    private static void broadcast(String msg) {
        synchronized (clientWriters) {
            for (PrintWriter writer : clientWriters) {
                writer.println(msg);
            }
        }
    }

    static class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String playerName;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);
                clientWriters.add(out);

                // รับชื่อผู้เล่น
                playerName = in.readLine();
                
                // สร้างผู้เล่นใหม่ที่ตำแหน่งสุ่ม
                Random rand = new Random();
                int startX = 100 + rand.nextInt(300);
                int startY = 300 + rand.nextInt(100);
                players.put(playerName, new PlayerState(100, startX, startY));

                System.out.println("JOIN: " + playerName + " at (" + startX + ", " + startY + ")");
                broadcast("JOIN:" + playerName);

                String line;
                while ((line = in.readLine()) != null) {
                    handleAction(playerName, line);
                }
            } catch (IOException e) {
                System.out.println(playerName + " disconnected");
            } finally {
                clientWriters.remove(out);
                if (playerName != null) {
                    players.remove(playerName);
                    System.out.println("LEAVE: " + playerName);
                }
                broadcast("LEAVE:" + playerName);
                try { socket.close(); } catch (IOException ignored) {}
            }
        }

        private void handleAction(String name, String action) {
            PlayerState p = players.get(name);
            if (p == null) return;

            // รองรับทั้ง format เก่าและใหม่
            if (action.startsWith("MOVE:")) {
                // Format: MOVE:x:y:direction
                String[] parts = action.split(":");
                if (parts.length >= 3) {
                    try {
                        p.x = Integer.parseInt(parts[1]);
                        p.y = Integer.parseInt(parts[2]);
                    } catch (NumberFormatException e) {
                        System.err.println("Invalid MOVE format: " + action);
                    }
                }
            } else {
                // Format เก่า: LEFT, RIGHT, UP, DOWN
                switch (action) {
                    case "LEFT": p.x -= 5; break;
                    case "RIGHT": p.x += 5; break;
                    case "UP": p.y -= 5; break;
                    case "DOWN": p.y += 5; break;
                    case "ATTACK":
                        for (Map.Entry<String, PlayerState> entry : players.entrySet()) {
                            if (!entry.getKey().equals(name)) {
                                PlayerState other = entry.getValue();
                                if (Math.abs(p.x - other.x) < 50 && Math.abs(p.y - other.y) < 50) {
                                    other.hp -= 10;
                                    if (other.hp < 0) other.hp = 0;
                                }
                            }
                        }
                        break;
                }
            }
        }
    }

    static class PlayerState {
        int hp, x, y;
        PlayerState(int hp, int x, int y) {
            this.hp = hp;
            this.x = x;
            this.y = y;
        }
    }
}