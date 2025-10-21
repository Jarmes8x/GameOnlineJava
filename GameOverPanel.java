import javax.swing.*;
import java.awt.*;
import java.util.List;

public class GameOverPanel extends JPanel {
    private final List<String> rankings;
    private final Client client;

    public GameOverPanel(List<String> rankings, Client client) {
        this.rankings = rankings;
        this.client = client;

        setLayout(new BorderLayout());
        setBackground(Color.BLACK);

        JLabel title = new JLabel("🏆 GAME OVER 🏆", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 60));
        title.setForeground(new Color(255, 223, 0));
        title.setBorder(BorderFactory.createEmptyBorder(40, 0, 40, 0));
        add(title, BorderLayout.NORTH);

        JPanel podiumPanel = createPodiumPanel();
        add(podiumPanel, BorderLayout.CENTER);

        JButton backButton = new JButton("Back to Main Menu");
        backButton.setFont(new Font("Arial", Font.BOLD, 20));
        backButton.setBackground(new Color(100, 149, 237));
        backButton.setForeground(Color.WHITE);
        backButton.setFocusPainted(false);
        backButton.setBorder(BorderFactory.createLineBorder(Color.WHITE, 2));
        backButton.addActionListener(e -> {
            rankings.clear();
            client.backToMainMenu();
        });

        JPanel bottomPanel = new JPanel();
        bottomPanel.setBackground(Color.BLACK);
        bottomPanel.add(backButton);
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 40, 0));
        add(bottomPanel, BorderLayout.SOUTH);
    }

    private JPanel createPodiumPanel() {
        return new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                setBackground(Color.BLACK);
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                int panelWidth = getWidth();
                int panelHeight = getHeight();
                int baseY = panelHeight - 80;
                int podiumWidth = 140;
                int podiumSpacing = 80;

                g2.setFont(new Font("Arial", Font.BOLD, 28));

                // 2nd Place
                if (rankings.size() >= 2) {
                    String player2Name = rankings.get(1);
                    g2.setColor(new Color(192, 192, 192)); // Silver
                    g2.fillRect(panelWidth / 2 - podiumWidth - podiumSpacing / 2, baseY - 120, podiumWidth, 120);
                    g2.setColor(Color.WHITE);
                    drawCenteredString(g2, "🥈 " + player2Name, panelWidth / 2 - podiumWidth / 2 - podiumSpacing / 2, baseY - 130);
                }

                // 1st Place
                if (rankings.size() >= 1) {
                    String player1Name = rankings.get(0);
                    g2.setColor(new Color(255, 215, 0)); // Gold
                    g2.fillRect(panelWidth / 2 - podiumWidth / 2, baseY - 180, podiumWidth, 180);
                    g2.setColor(Color.BLACK);
                    drawCenteredString(g2, "🥇 " + player1Name, panelWidth / 2, baseY - 190);
                }

                // 3rd Place
                if (rankings.size() >= 3) {
                    String player3Name = rankings.get(2);
                    g2.setColor(new Color(205, 127, 50)); // Bronze
                    g2.fillRect(panelWidth / 2 + podiumSpacing / 2, baseY - 90, podiumWidth, 90);
                    g2.setColor(Color.WHITE);
                    drawCenteredString(g2, "🥉 " + player3Name, panelWidth / 2 + podiumWidth / 2 + podiumSpacing / 2, baseY - 100);
                }
            }
        };
    }
    
    private void drawCenteredString(Graphics2D g, String text, int x, int y) {
        FontMetrics fm = g.getFontMetrics();
        int textWidth = fm.stringWidth(text);
        g.drawString(text, x - textWidth / 2, y);
    }
}