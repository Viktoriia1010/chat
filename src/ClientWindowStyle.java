import clser.TCPConnection;
import clser.TCPConnectionListener;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClientWindowStyle extends JFrame implements ActionListener, TCPConnectionListener {

    private static final String IP_ADDR = "localhost";
    private static final int PORT = 8080;
    private static final int WIDTH = 640;
    private static final int HEIGHT = 540;

    private static final String PREFIX_MSG = "__MSG__:";
    private static final String PREFIX_REACT = "__REACT__:";
    private static final String[] QUICK_REACTIONS = {"👍", "❤️", "😂", "🔥"};

    private static final Color BG_MAIN = new Color(30, 31, 34);
    private static final Color BG_HEADER = new Color(43, 45, 49);
    private static final Color BG_INPUT_BAR = new Color(43, 45, 49);
    private static final Color BG_FIELD = new Color(56, 58, 64);
    private static final Color BUBBLE_OTHER = new Color(49, 51, 56);
    private static final Color BUBBLE_SELF = new Color(88, 101, 242);
    private static final Color BUBBLE_SYSTEM = new Color(43, 45, 49);
    private static final Color TEXT_PRIMARY = new Color(242, 243, 245);
    private static final Color TEXT_MUTED = new Color(163, 166, 170);
    private static final Color ACCENT_GREEN = new Color(59, 165, 92);

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ClientWindowStyle::new);
    }

    private final JPanel messagesPanel = new JPanel();
    private final JScrollPane scrollPane;
    private final JTextField fieldNickname = new JTextField("Гость");
    private final JTextField fieldInput = new JTextField();
    private final JButton btnSend = new JButton("Отправить");
    private final JButton btnSound = new JButton("🔊");
    private final JButton btnClear = new JButton("🗑️");

    private final Map<String, MessageItemUI> messageRegistry = new ConcurrentHashMap<>();
    private final String instanceId = UUID.randomUUID().toString().substring(0, 8);
    private long localMsgCounter = 0;

    private TCPConnection connection;
    private boolean soundEnabled = true;

    private ClientWindowStyle() {
        super("PulseChat — Локальный TCP-мессенджер");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);
        setMinimumSize(new Dimension(460, 360));
        setLocationRelativeTo(null);
        setAlwaysOnTop(true);
        getContentPane().setBackground(BG_MAIN);
        setLayout(new BorderLayout());

        add(createHeaderPanel(), BorderLayout.NORTH);

        messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
        messagesPanel.setBackground(BG_MAIN);
        messagesPanel.setBorder(new EmptyBorder(12, 14, 12, 14));

        scrollPane = new JScrollPane(messagesPanel);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(BG_MAIN);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        add(createBottomPanel(), BorderLayout.SOUTH);

        setVisible(true);

        try {
            connection = new TCPConnection(this, IP_ADDR, PORT);
        } catch (IOException e) {
            printSystemMessage("Ошибка подключения: " + e.getMessage());
        }
    }

    private JPanel createHeaderPanel() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setBackground(BG_HEADER);
        header.setBorder(new EmptyBorder(10, 14, 10, 14));

        JPanel leftPanel = new JPanel(new BorderLayout(8, 2));
        leftPanel.setOpaque(false);

        JLabel statusLabel = new JLabel("● Подключено к " + IP_ADDR + ":" + PORT);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        statusLabel.setForeground(ACCENT_GREEN);

        JPanel nickRow = new JPanel(new BorderLayout(6, 0));
        nickRow.setOpaque(false);

        JLabel nickLabel = new JLabel("Ваш ник:");
        nickLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        nickLabel.setForeground(TEXT_MUTED);

        styleTextField(fieldNickname);
        fieldNickname.setFont(new Font("Segoe UI", Font.BOLD, 13));

        nickRow.add(nickLabel, BorderLayout.WEST);
        nickRow.add(fieldNickname, BorderLayout.CENTER);

        leftPanel.add(nickRow, BorderLayout.CENTER);
        leftPanel.add(statusLabel, BorderLayout.SOUTH);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actionsPanel.setOpaque(false);

        styleIconButton(btnSound, "Включить/выключить звук уведомлений");
        btnSound.addActionListener(e -> {
            soundEnabled = !soundEnabled;
            btnSound.setText(soundEnabled ? "🔊" : "🔇");
        });

        styleIconButton(btnClear, "Очистить историю в этом окне");
        btnClear.addActionListener(e -> {
            messagesPanel.removeAll();
            messageRegistry.clear();
            messagesPanel.revalidate();
            messagesPanel.repaint();
            printSystemMessage("История сообщений очищена");
        });

        actionsPanel.add(btnSound);
        actionsPanel.add(btnClear);

        header.add(leftPanel, BorderLayout.CENTER);
        header.add(actionsPanel, BorderLayout.EAST);
        return header;
    }

    private JPanel createBottomPanel() {
        JPanel bottomContainer = new JPanel();
        bottomContainer.setLayout(new BoxLayout(bottomContainer, BoxLayout.Y_AXIS));
        bottomContainer.setBackground(BG_INPUT_BAR);
        bottomContainer.setBorder(new EmptyBorder(6, 12, 10, 12));

        String[] emojis = {"😀", "👍", "🔥", "❤️", "😂", "🎉"};
        JPanel emojiBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        emojiBar.setOpaque(false);
        emojiBar.setBorder(new EmptyBorder(0, 0, 6, 0));

        for (String emoji : emojis) {
            JButton emojiBtn = new JButton(emoji);
            emojiBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
            emojiBtn.setForeground(TEXT_PRIMARY);
            emojiBtn.setBackground(BG_FIELD);
            emojiBtn.setBorder(new EmptyBorder(3, 8, 3, 8));
            emojiBtn.setFocusPainted(false);
            emojiBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            emojiBtn.addActionListener(e -> {
                fieldInput.setText(fieldInput.getText() + emoji);
                fieldInput.requestFocusInWindow();
            });
            emojiBar.add(emojiBtn);
        }

        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setOpaque(false);

        styleTextField(fieldInput);
        fieldInput.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        fieldInput.addActionListener(this);

        btnSend.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnSend.setForeground(Color.WHITE);
        btnSend.setBackground(BUBBLE_SELF);
        btnSend.setBorder(new EmptyBorder(8, 16, 8, 16));
        btnSend.setFocusPainted(false);
        btnSend.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnSend.addActionListener(this);

        inputRow.add(fieldInput, BorderLayout.CENTER);
        inputRow.add(btnSend, BorderLayout.EAST);

        bottomContainer.add(emojiBar);
        bottomContainer.add(inputRow);
        return bottomContainer;
    }

    private void styleTextField(JTextField field) {
        field.setBackground(BG_FIELD);
        field.setForeground(TEXT_PRIMARY);
        field.setCaretColor(TEXT_PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(78, 80, 88), 1, true),
                new EmptyBorder(6, 10, 6, 10)
        ));
    }

    private void styleIconButton(JButton button, String tooltip) {
        button.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
        button.setForeground(TEXT_PRIMARY);
        button.setBackground(BG_FIELD);
        button.setToolTipText(tooltip);
        button.setBorder(new EmptyBorder(6, 10, 6, 10));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private String currentNickname() {
        String nick = fieldNickname.getText().trim();
        if (nick.isEmpty()) {
            nick = "Гость";
            fieldNickname.setText(nick);
        }
        return nick;
    }

    private void sendCurrentMessage() {
        String msg = fieldInput.getText().trim();
        if (msg.isEmpty() || connection == null) {
            return;
        }
        String nick = currentNickname();
        localMsgCounter++;
        String msgId = instanceId + "-" + localMsgCounter;

        fieldInput.setText("");
        connection.sendString(PREFIX_MSG + msgId + ":" + nick + ":" + msg);
    }

    private void sendReaction(String msgId, String emoji) {
        if (connection == null || msgId == null || msgId.isEmpty()) {
            return;
        }
        String actor = currentNickname();
        connection.sendString(PREFIX_REACT + msgId + ":" + emoji + ":" + actor);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        sendCurrentMessage();
    }

    @Override
    public void onConnectionReady(TCPConnection tcpConnection) {
        printSystemMessage("Соединение установлено");
    }

    @Override
    public void onReceiveString(TCPConnection tcpConnection, String value) {
        if (value == null) {
            return;
        }
        if (value.startsWith(PREFIX_REACT)) {
            handleIncomingReaction(value.substring(PREFIX_REACT.length()));
        } else if (value.startsWith(PREFIX_MSG)) {
            handleIncomingProtocolMessage(value.substring(PREFIX_MSG.length()));
        } else {
            printChatMessage(null, value);
        }
    }

    @Override
    public void onDisconnect(TCPConnection tcpConnection) {
        printSystemMessage("Соединение закрыто");
    }

    @Override
    public void onException(TCPConnection tcpConnection, IOException e) {
        printSystemMessage("Ошибка соединения: " + e.getMessage());
    }

    private void handleIncomingProtocolMessage(String payload) {
        int firstColon = payload.indexOf(':');
        if (firstColon <= 0) {
            printChatMessage(null, payload);
            return;
        }
        String msgId = payload.substring(0, firstColon);
        String rest = payload.substring(firstColon + 1);
        int secondColon = rest.indexOf(':');
        if (secondColon <= 0) {
            printChatMessage(msgId, rest);
            return;
        }
        String sender = rest.substring(0, secondColon).trim();
        String body = rest.substring(secondColon + 1);
        printChatMessage(msgId, sender + ": " + body);
    }

    private void handleIncomingReaction(String payload) {
        int firstColon = payload.indexOf(':');
        if (firstColon <= 0) {
            return;
        }
        String msgId = payload.substring(0, firstColon);
        String rest = payload.substring(firstColon + 1);
        int lastColon = rest.lastIndexOf(':');
        if (lastColon <= 0) {
            return;
        }
        String emoji = rest.substring(0, lastColon);
        String actor = rest.substring(lastColon + 1).trim();

        SwingUtilities.invokeLater(() -> {
            MessageItemUI item = messageRegistry.get(msgId);
            if (item != null) {
                item.toggleReaction(emoji, actor);
                messagesPanel.revalidate();
                messagesPanel.repaint();
            }
        });
    }

    private void printSystemMessage(String text) {
        SwingUtilities.invokeLater(() -> {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 4));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));

            RoundedPanel pill = new RoundedPanel(12, BUBBLE_SYSTEM);
            pill.setBorder(new EmptyBorder(4, 12, 4, 12));

            JLabel label = new JLabel(text + " · " + LocalTime.now().format(TIME_FORMAT));
            label.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            label.setForeground(TEXT_MUTED);

            pill.add(label);
            row.add(pill);
            appendRow(row);
        });
    }

    private synchronized void printChatMessage(String explicitMsgId, String rawMessage) {
        SwingUtilities.invokeLater(() -> {
            String msgId = (explicitMsgId != null && !explicitMsgId.isEmpty())
                    ? explicitMsgId
                    : UUID.randomUUID().toString();

            String sender = "Собеседник";
            String body = rawMessage;

            int separatorIdx = rawMessage.indexOf(": ");
            if (separatorIdx > 0) {
                sender = rawMessage.substring(0, separatorIdx).trim();
                body = rawMessage.substring(separatorIdx + 2);
            }

            String currentNick = fieldNickname.getText().trim();
            boolean isSelf = !currentNick.isEmpty() && sender.equals(currentNick);

            JPanel row = new JPanel(new FlowLayout(isSelf ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 4));
            row.setOpaque(false);

            if (!isSelf) {
                row.add(new AvatarBadge(sender));
                row.add(Box.createHorizontalStrut(8));
            }

            RoundedPanel bubble = new RoundedPanel(14, isSelf ? BUBBLE_SELF : BUBBLE_OTHER);
            bubble.setLayout(new BoxLayout(bubble, BoxLayout.Y_AXIS));
            bubble.setBorder(new EmptyBorder(8, 12, 8, 12));

            JLabel senderLabel = new JLabel(isSelf ? "Вы (" + sender + ")" : sender);
            senderLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            senderLabel.setForeground(isSelf ? new Color(224, 227, 255) : colorForNickname(sender));

            JLabel bodyLabel = new JLabel("<html><body style='width: 260px; word-wrap: break-word;'>"
                    + escapeHtml(body) + "</body></html>");
            bodyLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));
            bodyLabel.setForeground(TEXT_PRIMARY);

            JPanel footerRow = new JPanel(new BorderLayout(8, 0));
            footerRow.setOpaque(false);

            JPanel reactionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            reactionsPanel.setOpaque(false);

            MessageItemUI itemUI = new MessageItemUI(msgId, reactionsPanel, isSelf);
            messageRegistry.put(msgId, itemUI);

            for (String emoji : QUICK_REACTIONS) {
                JButton reactBtn = itemUI.createReactionButton(emoji);
                reactionsPanel.add(reactBtn);
            }

            JLabel timeLabel = new JLabel(LocalTime.now().format(TIME_FORMAT));
            timeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            timeLabel.setForeground(isSelf ? new Color(210, 214, 255) : TEXT_MUTED);

            footerRow.add(reactionsPanel, BorderLayout.CENTER);
            footerRow.add(timeLabel, BorderLayout.EAST);

            bubble.add(senderLabel);
            bubble.add(Box.createVerticalStrut(2));
            bubble.add(bodyLabel);
            bubble.add(Box.createVerticalStrut(6));
            bubble.add(footerRow);

            row.add(bubble);
            appendRow(row);

            if (!isSelf && soundEnabled) {
                Toolkit.getDefaultToolkit().beep();
            }
        });
    }

    private void appendRow(JPanel row) {
        messagesPanel.add(row);
        messagesPanel.revalidate();
        messagesPanel.repaint();
        SwingUtilities.invokeLater(() -> {
            JScrollBar bar = scrollPane.getVerticalScrollBar();
            bar.setValue(bar.getMaximum());
        });
    }

    private static Color colorForNickname(String nickname) {
        Color[] palette = {
                new Color(114, 137, 218),
                new Color(67, 181, 129),
                new Color(250, 166, 26),
                new Color(233, 114, 165),
                new Color(87, 196, 229),
                new Color(180, 126, 240)
        };
        int idx = Math.abs(nickname.hashCode()) % palette.length;
        return palette[idx];
    }

    private static String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    private final class MessageItemUI {
        private final String msgId;
        private final boolean isSelfBubble;
        private final Map<String, Set<String>> emojiToActors = new LinkedHashMap<>();
        private final Map<String, JButton> emojiButtons = new HashMap<>();

        private MessageItemUI(String msgId, JPanel reactionsPanel, boolean isSelfBubble) {
            this.msgId = msgId;
            this.isSelfBubble = isSelfBubble;
            for (String emoji : QUICK_REACTIONS) {
                emojiToActors.put(emoji, new HashSet<>());
            }
        }

        private JButton createReactionButton(String emoji) {
            JButton btn = new JButton(emoji);
            btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 11));
            btn.setMargin(new Insets(1, 5, 1, 5));
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> sendReaction(msgId, emoji));
            emojiButtons.put(emoji, btn);
            refreshButton(emoji);
            return btn;
        }

        private void toggleReaction(String emoji, String actor) {
            Set<String> actors = emojiToActors.computeIfAbsent(emoji, k -> new HashSet<>());
            if (actors.contains(actor)) {
                actors.remove(actor);
            } else {
                actors.add(actor);
            }
            refreshButton(emoji);
        }

        private void refreshButton(String emoji) {
            JButton btn = emojiButtons.get(emoji);
            if (btn == null) {
                return;
            }
            Set<String> actors = emojiToActors.getOrDefault(emoji, Set.of());
            int count = actors.size();
            String me = currentNickname();
            boolean clickedByMe = actors.contains(me);

            btn.setText(count > 0 ? emoji + " " + count : emoji);
            btn.setToolTipText(count > 0 ? "Поставили: " + String.join(", ", actors) : "Поставить реакцию " + emoji);

            if (clickedByMe) {
                btn.setBackground(isSelfBubble ? new Color(118, 130, 255) : new Color(88, 101, 242));
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createLineBorder(new Color(165, 175, 255), 1, true));
            } else {
                btn.setBackground(isSelfBubble ? new Color(72, 83, 212) : new Color(64, 67, 74));
                btn.setForeground(TEXT_MUTED);
                btn.setBorder(BorderFactory.createLineBorder(new Color(95, 98, 106), 1, true));
            }
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fillColor;

        private RoundedPanel(int radius, Color fillColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fillColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), radius, radius));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class AvatarBadge extends JPanel {
        private final String initial;
        private final Color badgeColor;

        private AvatarBadge(String nickname) {
            String trimmed = nickname.trim();
            this.initial = trimmed.isEmpty() ? "?" : trimmed.substring(0, 1).toUpperCase();
            this.badgeColor = colorForNickname(trimmed);
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setMaximumSize(new Dimension(34, 34));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(badgeColor);
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);

            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
            FontMetrics fm = g2.getFontMetrics();
            int x = (getWidth() - fm.stringWidth(initial)) / 2;
            int y = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(initial, x, y);
            g2.dispose();
        }
    }
}