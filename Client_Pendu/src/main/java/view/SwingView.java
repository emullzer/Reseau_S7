package view;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SwingView implements GameView {

    private static final String DEFAULT_HOST = "172.20.10.3";
    private static final int DEFAULT_PORT = 5001;

    private static final String CARD_CONNECT = "connect";
    private static final String CARD_GAME = "game";
    private int maxAttempts = 0;
    private final HangmanPanel hangmanPanel = new HangmanPanel(6);

    private final JFrame frame = new JFrame("Jeu du pendu");
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);


    private final JTextField hostField = new JTextField(DEFAULT_HOST, 15);
    private final JTextField nameField = new JTextField(15);
    private final JTextField tokenField = new JTextField(15);
    private final JButton connectButton = new JButton("Se connecter");
    private final JButton resumeWithTokenButton = new JButton("Reprendre avec token");
    private final JLabel connectStatus = new JLabel(" ");

    private final JLabel wordLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel roomLabel = new JLabel("Mode : -");
    private final JTextField tokenDisplayField = new JTextField("-", 16);
    private final JLabel attemptsLabel = new JLabel("Essais restants : -");
    private final JLabel triedLabel = new JLabel("Lettres jouées : -");
    private final JLabel timerLabel = new JLabel("Temps : -");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JButton newGameButton = new JButton("Nouvelle partie (Solo)");
    private final JButton createRoomButton = new JButton("Créer une room");
    private final JButton joinRoomButton = new JButton("Rejoindre une room");
    private final JButton quitGameButton = new JButton("Quitter la partie");
    private final JButton rawButton = new JButton("Message brut");
    private final JButton quitButton = new JButton("Quitter");
    private final Map<Character, JButton> keys = new HashMap<>();

    private final JTextArea chatArea = new JTextArea(12, 22);
    private final JTextField chatInput = new JTextField();
    private final JButton chatSendButton = new JButton("Envoyer");

    private ViewListener listener;
    private boolean playing;
    private List<Character> lastTried = List.of();

    //créer les deux écrans CONNECT ou GAME, configure la fenêtre et désactive les boutons de partie et le chat
    public SwingView() {
        root.add(buildConnectPanel(), CARD_CONNECT);
        root.add(buildGamePanel(), CARD_GAME);
        frame.setContentPane(root);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(860, 640);
        frame.setLocationRelativeTo(null);
        newGameButton.setEnabled(false);
        createRoomButton.setEnabled(false);
        joinRoomButton.setEnabled(false);
        quitGameButton.setEnabled(false);
        chatInput.setEnabled(false);
        chatSendButton.setEnabled(false);
    }

    //rend la fenetre visible
    public void show() {
        frame.setVisible(true);
    }

    //met le texte Code : room ou Mode : Solo
    public void setRoomInfo(String info) {
        SwingUtilities.invokeLater(() -> roomLabel.setText(info));
    }

    //Affiche le token ou -
    public void setTokenInfo(String token) {
        SwingUtilities.invokeLater(() -> {
            String value = (token == null || token.isBlank()) ? "-" : token;
            tokenDisplayField.setText(value);
            tokenField.setText(value.equals("-") ? "" : value);
        });
    }

    //prérempli les infos avant la connexion si on les a
    public void prefillConnection(String host, int port, String playerName, String token) {
        SwingUtilities.invokeLater(() -> {
            if (host != null && !host.isBlank()) {
                hostField.setText(host + ":" + port);
            }
            if (playerName != null && !playerName.isBlank()) {
                nameField.setText(playerName);
            }
            if (token != null && !token.isBlank()) {
                tokenField.setText(token);
                tokenDisplayField.setText(token);
                connectStatus.setForeground(new Color(0, 110, 0));
                connectStatus.setText("Session précédente détectée (token pré-rempli)");
            }
        });
    }

    //ajoute une ligne au chat et fais défiler vers le bas
    public void appendChat(String sender, String message) {
        SwingUtilities.invokeLater(() -> {
            chatArea.append(sender + " : " + message + "\n");
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }

    //permet de vider le chat
    public void clearChat() {
        SwingUtilities.invokeLater(() -> chatArea.setText(""));
    }

    //permet d'afficher le timer
    public void showTimer(int seconds) {
        SwingUtilities.invokeLater(() -> {
            timerLabel.setText("Temps : " + seconds + " s");
            timerLabel.setForeground(seconds <= 2 ? Color.RED : Color.BLACK);
        });
    }

    //permet d'avoir les éléments dispo sur l'affichage
    public void applyUIState(boolean keyboardEnabled, boolean chatEnabled, boolean newGameEnabled,
                             boolean createRoomEnabled, boolean joinRoomEnabled, boolean resumeEnabled,
                             boolean quitGameEnabled, String screen) {
        SwingUtilities.invokeLater(() -> {

            for (JButton button : keys.values()) {
                button.setEnabled(keyboardEnabled);
            }

            chatInput.setEnabled(chatEnabled);
            chatSendButton.setEnabled(chatEnabled);
            newGameButton.setEnabled(newGameEnabled);
            createRoomButton.setEnabled(createRoomEnabled);
            joinRoomButton.setEnabled(joinRoomEnabled);
            quitGameButton.setEnabled(quitGameEnabled);
            //pour afficher le bon écran
            if ("CONNECT".equals(screen)) {
                cards.show(root, CARD_CONNECT);
            } else if ("GAME".equals(screen)) {
                cards.show(root, CARD_GAME);
            }
        });
    }

    //
    @Override
    public void setListener(ViewListener listener) {
        this.listener = listener;
    }

    //faire l'affichage de la connexion en court
    @Override
    public void showConnecting() {
        SwingUtilities.invokeLater(() -> {
            connectButton.setEnabled(false);
            connectStatus.setForeground(Color.DARK_GRAY);
            connectStatus.setText("Connexion en cours...");
        });
    }

    //remet l'affichage à zero et l'affiche
    @Override
    public void showConnected() {
        SwingUtilities.invokeLater(() -> {

            connectButton.setEnabled(true);
            connectStatus.setText(" ");
            playing = false;
            lastTried = List.of();
            refreshKeys();
            wordLabel.setText(" ");
            roomLabel.setText("Mode : -");
            attemptsLabel.setText("Essais restants : -");
            triedLabel.setText("Lettres jouées : -");
            timerLabel.setText("Temps : -");
            timerLabel.setForeground(Color.BLACK);
            hangmanPanel.setErrors(0);
            maxAttempts = 0;
            chatArea.setText("");
            chatInput.setEnabled(false);
            chatSendButton.setEnabled(false);
            newGameButton.setEnabled(true);
            createRoomButton.setEnabled(true);
            joinRoomButton.setEnabled(true);
            quitGameButton.setEnabled(false);
            setStatus("Connecté", Color.DARK_GRAY);
            cards.show(root, CARD_GAME);
        });
    }

    //met à jour le state
    @Override
    public void showState(String word, List<Character> triedLetters, int remainingAttempts) {
        List<Character> tried = List.copyOf(triedLetters);
        SwingUtilities.invokeLater(() -> {
            playing = true;
            lastTried = tried;
            if (maxAttempts == 0) {
                maxAttempts = remainingAttempts;
                hangmanPanel.setMaxAttempts(maxAttempts);
            }
            wordLabel.setText(spaced(word));
            attemptsLabel.setText("Essais restants : " + remainingAttempts);
            triedLabel.setText("Lettres jouées : " + (tried.isEmpty() ? "-" : joined(tried)));
            hangmanPanel.setErrors(maxAttempts - remainingAttempts);
            chatInput.setEnabled(true);
            chatSendButton.setEnabled(true);
            newGameButton.setEnabled(false);
            createRoomButton.setEnabled(false);
            joinRoomButton.setEnabled(false);
            quitGameButton.setEnabled(true);
            refreshKeys();
            setStatus(" ", Color.DARK_GRAY);
            cards.show(root, CARD_GAME);
        });
    }

    //permet d'afficher une erreur
    @Override
    public void showError(String message) {
        SwingUtilities.invokeLater(() -> {
            connectButton.setEnabled(true);
            connectStatus.setForeground(Color.RED);
            connectStatus.setText(message);
            setStatus(message, Color.RED);
            refreshKeys();
        });
    }

    //affichage quand connexion perdue
    @Override
    public void showDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            playing = false;
            refreshKeys();
            connectButton.setEnabled(true);
            chatInput.setEnabled(false);
            chatSendButton.setEnabled(false);
            newGameButton.setEnabled(false);
            createRoomButton.setEnabled(false);
            joinRoomButton.setEnabled(false);
            quitGameButton.setEnabled(false);
            timerLabel.setText("Temps : -");
            timerLabel.setForeground(Color.BLACK);
            setStatus("Connexion perdue : " + reason, Color.RED);
        });
    }

    //affiche gagné ou perdu avec le mot
    @Override
    public void showGameOver(boolean won, String word) {
        SwingUtilities.invokeLater(() -> {
            if (!won && maxAttempts > 0) {
                hangmanPanel.setErrors(maxAttempts);
            }
            maxAttempts = 0;
            playing = false;
            refreshKeys();
            newGameButton.setEnabled(true);
            createRoomButton.setEnabled(true);
            joinRoomButton.setEnabled(true);
            timerLabel.setText("Temps : -");
            timerLabel.setForeground(Color.BLACK);
            if (word != null) {
                wordLabel.setText(spaced(word));
            }
            if (won) {
                setStatus("Gagné !", new Color(0, 130, 0));
            } else {
                setStatus("Perdu ! Le mot était : " + (word == null ? "?" : word), Color.RED);
            }
        });
    }

    //créé l'écran de connexion et connecte ses événements
    private JPanel buildConnectPanel() {
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Serveur (IP:port) :"));
        form.add(hostField);
        form.add(new JLabel("Pseudo :"));
        form.add(nameField);
        form.add(new JLabel("Token (optionnel) :"));
        form.add(tokenField);
        form.add(resumeWithTokenButton);
        form.add(connectButton);

        JPanel box = new JPanel(new BorderLayout(0, 10));
        JLabel title = new JLabel("Jeu du pendu", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        connectStatus.setHorizontalAlignment(SwingConstants.CENTER);
        box.add(title, BorderLayout.NORTH);
        box.add(form, BorderLayout.CENTER);
        box.add(connectStatus, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(box);

        connectButton.addActionListener(e -> connectClicked());
        resumeWithTokenButton.addActionListener(e -> resumeWithTokenClicked());
        nameField.addActionListener(e -> connectClicked()); // Entrée valide aussi
        hostField.addActionListener(e -> connectClicked()); // Entrée valide aussi
        tokenField.addActionListener(e -> resumeWithTokenClicked());
        return panel;
    }

    //créé l'écran de jeu et branche ses événement
    private JPanel buildGamePanel() {
        wordLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 40));
        wordLabel.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));

        JPanel infoPanel = new JPanel(new GridLayout(0, 1, 5, 5));
        roomLabel.setFont(roomLabel.getFont().deriveFont(Font.BOLD, 14f));
        timerLabel.setFont(timerLabel.getFont().deriveFont(Font.BOLD, 14f));
        tokenDisplayField.setEditable(false);
        tokenDisplayField.setBorder(BorderFactory.createTitledBorder("Token de reprise"));
        tokenDisplayField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        infoPanel.add(roomLabel);
        infoPanel.add(tokenDisplayField);
        infoPanel.add(attemptsLabel);
        infoPanel.add(triedLabel);
        infoPanel.add(timerLabel);

        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);

        JPanel chatInputPanel = new JPanel(new BorderLayout(4, 0));
        chatInputPanel.add(chatInput, BorderLayout.CENTER);
        chatInputPanel.add(chatSendButton, BorderLayout.EAST);

        Runnable sendChatAction = () -> {
            String text = chatInput.getText().trim();
            if (!text.isEmpty() && listener != null) {
                listener.onChatMessage(text);
                chatInput.setText("");
            }
        };
        chatSendButton.addActionListener(e -> sendChatAction.run());
        chatInput.addActionListener(e -> sendChatAction.run());

        JPanel chatPanel = new JPanel(new BorderLayout(0, 5));
        chatPanel.setBorder(BorderFactory.createTitledBorder("Chat"));
        chatPanel.add(chatScroll, BorderLayout.CENTER);
        chatPanel.add(chatInputPanel, BorderLayout.SOUTH);

        JPanel side = new JPanel(new BorderLayout(0, 10));
        side.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        side.add(infoPanel, BorderLayout.NORTH);
        side.add(chatPanel, BorderLayout.CENTER);

        JPanel keyboard = new JPanel(new GridLayout(2, 13, 3, 3));
        keyboard.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        for (char c = 'A'; c <= 'Z'; c++) {
            final char letter = c;
            JButton button = new JButton(String.valueOf(c));
            button.setMargin(new Insets(4, 2, 4, 2));
            button.setEnabled(false);
            button.addActionListener(e -> letterClicked(letter));
            keys.put(c, button);
            keyboard.add(button);
        }

        JPanel buttons = new JPanel();
        buttons.add(newGameButton);
        buttons.add(createRoomButton);
        buttons.add(joinRoomButton);
        buttons.add(quitGameButton);
        buttons.add(quitButton);

        JPanel bottom = new JPanel(new GridLayout(2, 1));
        bottom.add(buttons);
        bottom.add(statusLabel);

        JPanel south = new JPanel(new BorderLayout());
        south.add(keyboard, BorderLayout.CENTER);
        south.add(bottom, BorderLayout.SOUTH);

        newGameButton.addActionListener(e -> {
            if (listener != null) {
                clearChat();
                listener.onNewGame();
            }
        });
        createRoomButton.addActionListener(e -> {
            if (listener != null) {
                clearChat();
                listener.onCreateRoom();
            }
        });
        joinRoomButton.addActionListener(e -> {
            String code = JOptionPane.showInputDialog(frame, "Code de la room à rejoindre :");
            if (code != null && !code.trim().isEmpty() && listener != null) {
                clearChat();
                listener.onJoinRoom(code.trim().toUpperCase());
            }
        });
        quitGameButton.addActionListener(e -> {
            if (listener != null) {
                listener.onQuitGame();
            }
        });
        rawButton.addActionListener(e -> rawClicked());
        quitButton.addActionListener(e -> {
            if (listener != null) {
                listener.onQuit();
            }
        });

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(wordLabel, BorderLayout.NORTH);
        panel.add(hangmanPanel, BorderLayout.CENTER);
        panel.add(side, BorderLayout.EAST);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }//
    //permet de découper IP et port et appliquer les valeurs par défaut quand on lance l'interface
    private String[] parseHostPort() {
        String hostPortInput = hostField.getText().trim();
        String host = DEFAULT_HOST;
        int port = DEFAULT_PORT;

        if (!hostPortInput.isEmpty()) {
            if (hostPortInput.contains(":")) {
                String[] parts = hostPortInput.split(":");
                host = parts[0].trim();
                try {
                    port = Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    connectStatus.setForeground(Color.RED);
                    connectStatus.setText("Port invalide. Format: IP:port");
                    return null;
                }
            } else {
                host = hostPortInput;
            }
        }
        return new String[]{host, String.valueOf(port)};
    }

    //permet de vérifier le pseudo, le listener et onConnect
    private void connectClicked() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            connectStatus.setForeground(Color.RED);
            connectStatus.setText("Le pseudo est obligatoire");
            return;
        }
        String[] hp = parseHostPort();
        if (hp != null && listener != null) {
            listener.onConnect(hp[0], Integer.parseInt(hp[1]), name);
        }
    }

    //vérifie pseudo et token puis onResumeWithToken
    private void resumeWithTokenClicked() {
        String name = nameField.getText().trim();
        String token = tokenField.getText().trim();
        if (name.isEmpty() || token.isEmpty()) {
            connectStatus.setForeground(Color.RED);
            connectStatus.setText("Le pseudo et le token sont obligatoires pour reprendre");
            return;
        }
        String[] hp = parseHostPort();
        if (hp != null && listener != null) {
            listener.onResumeWithToken(hp[0], Integer.parseInt(hp[1]), name, token);
        }
    }

    //désactive le clavier puis onLetter
    private void letterClicked(char letter) {
        for (JButton button : keys.values()) {
            button.setEnabled(false);
        }
        if (listener != null) {
            listener.onLetter(letter);
        }
    }

    //pour les tests
    private void rawClicked() {
        String line = JOptionPane.showInputDialog(frame, "Ligne à envoyer telle quelle :");
        if (line != null && listener != null) {
            listener.onRawMessage(line);
        }
    }

    //active une touche si une  game est en cours et que la lettre n'a pas été jouer
    private void refreshKeys() {
        for (Map.Entry<Character, JButton> entry : keys.entrySet()) {
            boolean enabled = playing && !lastTried.contains(entry.getKey());
            entry.getValue().setEnabled(enabled);
        }
    }
    //texte et couleur de la ligne de statut
    private void setStatus(String text, Color color) {
        statusLabel.setForeground(color);
        statusLabel.setText(text);
    }
    //permet d'espacer les lettre par exemple _AB_ devient _ A B _ pour le mot masqué
    private String spaced(String word) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(word.charAt(i));
        }
        return sb.toString();
    }


    //permet d'ajouter une lettre aux lettres jouées
    private String joined(List<Character> letters) {
        StringBuilder sb = new StringBuilder();
        for (char c : letters) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(c);
        }
        return sb.toString();
    }
}