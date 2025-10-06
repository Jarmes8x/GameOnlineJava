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

        while (true) {
            Socket socket = serverSocket.accept();
            new Thread(new ClientHandler(socket)).start();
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

                // ชื่อผู้เล่น
                playerName = in.readLine();
                players.put(playerName, new PlayerState(100, 100, 250));

                broadcast("JOIN " + playerName);

                String line;
                while ((line = in.readLine()) != null) {
                    handleAction(playerName, line);
                }
            } catch (IOException e) {
                System.out.println(playerName + " disconnected");
            } finally {
                clientWriters.remove(out);
                if (playerName != null) players.remove(playerName);
                broadcast("LEAVE " + playerName);
                try { socket.close(); } catch (IOException ignored) {}
            }
        }

        private void handleAction(String name, String action) {
            PlayerState p = players.get(name);
            if (p == null) return;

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
                            }
                        }
                    }
                    break;
            }
            broadcastState();
        }

        private void broadcast(String msg) {
            synchronized (clientWriters) {
                for (PrintWriter writer : clientWriters) {
                    writer.println(msg);
                }
            }
        }

        private void broadcastState() {
            StringBuilder sb = new StringBuilder("STATE ");
            for (Map.Entry<String, PlayerState> entry : players.entrySet()) {
                PlayerState ps = entry.getValue();
                sb.append(entry.getKey()).append(",")
                        .append(ps.x).append(",")
                        .append(ps.y).append(",")
                        .append(ps.hp).append(";");
            }
            broadcast(sb.toString());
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
