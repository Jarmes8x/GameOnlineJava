import java.io.*;
import java.net.*;
import java.util.*;

public class Server {
    private static final int PORT = 12345;
    private static Map<String, PlayerState> players = new HashMap<>();
    private static Set<PrintWriter> clientWriters = Collections.synchronizedSet(new HashSet<>());

    // ✅ ระบบดาบ
    private static boolean swordPickedUp = false;
    private static final int SWORD_X = 380;
    private static final int SWORD_Y = 350;
    private static final int PICKUP_RANGE = 50;
    
    // ✅ เก็บรายชื่อผู้เล่นที่เข้าใกล้ดาบในแต่ละเฟรม
    private static Set<String> playersNearSword = Collections.synchronizedSet(new HashSet<>());

    public static void main(String[] args) throws IOException {
        ServerSocket serverSocket = new ServerSocket(PORT);
        System.out.println("Battle Server running on port " + PORT);

        // Thread สำหรับส่งข้อมูล state และตรวจสอบการหยิบดาบ
        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(50);
                    checkSwordPickup();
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

    // ✅ ตรวจสอบว่ามีผู้เล่นเข้าใกล้ดาบหรือไม่
    private static void checkSwordPickup() {
        if (swordPickedUp || playersNearSword.isEmpty()) return;

        // ถ้ามีคนเข้าใกล้ ให้สุ่มเลือก
        synchronized (playersNearSword) {
            if (!playersNearSword.isEmpty()) {
                List<String> candidates = new ArrayList<>(playersNearSword);
                Random rand = new Random();
                String winner = candidates.get(rand.nextInt(candidates.size()));
                
                // ให้ดาบกับผู้ชนะ
                PlayerState winnerState = players.get(winner);
                if (winnerState != null) {
                    winnerState.hasSword = true;
                    swordPickedUp = true;
                    
                    System.out.println("🗡️ " + winner + " picked up the sword!");
                    broadcast("SWORD_PICKED:" + winner);
                }
                
                playersNearSword.clear();
            }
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
              .append(":").append(ps.hp)
              .append(":").append(ps.hasSword);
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

                playerName = in.readLine();
                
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
                    playersNearSword.remove(playerName);
                    System.out.println("LEAVE: " + playerName);
                }
                broadcast("LEAVE:" + playerName);
                try { socket.close(); } catch (IOException ignored) {}
            }
        }

        private void handleAction(String name, String action) {
            PlayerState p = players.get(name);
            if (p == null) return;

            if (action.startsWith("MOVE:")) {
                String[] parts = action.split(":");
                if (parts.length >= 3) {
                    try {
                        p.x = Integer.parseInt(parts[1]);
                        p.y = Integer.parseInt(parts[2]);
                    } catch (NumberFormatException e) {
                        System.err.println("Invalid MOVE format: " + action);
                    }
                }
            } 
            // ✅ รับคำขอหยิบดาบ
            else if (action.equals("PICKUP_SWORD")) {
                if (!swordPickedUp) {
                    // ตรวจสอบว่าอยู่ในระยะหรือไม่
                    double distance = Math.sqrt(
                        Math.pow(SWORD_X + 20 - (p.x + 32), 2) + 
                        Math.pow(SWORD_Y + 20 - (p.y + 32), 2)
                    );
                    
                    if (distance <= PICKUP_RANGE) {
                        playersNearSword.add(name);
                        System.out.println(name + " is near the sword (distance: " + distance + ")");
                    }
                }
            }
            else {
                // Format เก่า: LEFT, RIGHT, UP, DOWN
                switch (action) {
                    case "LEFT": p.x -= 5; break;
                    case "RIGHT": p.x += 5; break;
                    case "UP": p.y -= 5; break;
                    case "DOWN": p.y += 5; break;
                    case "ATTACK":
                        // ✅ ต้องมีดาบถึงจะโจมตีได้
                        if (p.hasSword) {
                            for (Map.Entry<String, PlayerState> entry : players.entrySet()) {
                                if (!entry.getKey().equals(name)) {
                                    PlayerState other = entry.getValue();
                                    if (Math.abs(p.x - other.x) < 50 && Math.abs(p.y - other.y) < 50) {
                                        other.hp -= 10;
                                        if (other.hp < 0) other.hp = 0;
                                    }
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
        boolean hasSword = false;
        
        PlayerState(int hp, int x, int y) {
            this.hp = hp;
            this.x = x;
            this.y = y;
        }
    }
}