package controller;

import network.LineListener;
import network.TcpClient;
import protocol.MessageCodec;
import protocol.enumMessage.MessageError;
import protocol.message.*;
import view.SwingView;
import view.ViewListener;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class GameController implements ViewListener {

    private final SwingView view;
    private final MessageCodec codec = new MessageCodec();
    private final TokenStore tokenStore = new TokenStore();

    private final AtomicInteger requestCounter = new AtomicInteger(1);
    private final AtomicReference<TcpClient> clientRef = new AtomicReference<>();
    private final AtomicReference<String> hostRef = new AtomicReference<>("127.0.0.1");
    private final AtomicReference<Integer> portRef = new AtomicReference<>(5001);
    private final AtomicReference<String> playerNameRef = new AtomicReference<>("");
    private final AtomicReference<String> sessionIdRef = new AtomicReference<>();
    private final AtomicBoolean intentionalQuit = new AtomicBoolean(false);

    private final LineListener listener = new LineListener() {
        @Override
        public void onLine(String line) {
            try {
                Message msg = codec.decode(line);
                if (msg instanceof HelloMessage hello) {
                    if (hello.isHasActiveSession() && hello.getSessionId() != null) {
                        sessionIdRef.set(hello.getSessionId());
                        view.setTokenInfo(hello.getSessionId());
                    } else {
                        sessionIdRef.set(null);
                        view.setTokenInfo("-");
                        tokenStore.clear();
                    }
                } else if (msg instanceof StateMessage state) {
                    String sid = state.getSessionId();
                    sessionIdRef.set(sid);
                    view.setTokenInfo(sid);
                    if (sid.length() == 4) {
                        view.setRoomInfo("Code Room : " + sid);
                    } else {
                        view.setRoomInfo("Mode : Solo");
                    }
                    // Afficher le timer s'il est présent dans le message STATE
                    if (state.getRemainingSeconds().isPresent()) {
                        view.showTimer(state.getRemainingSeconds().get());
                    }
                    switch (state.getState()) {
                        case IN_PROGRESS -> {
                            tokenStore.save(hostRef.get(), portRef.get(), playerNameRef.get(), sid);
                            view.showState(
                                    state.getWord(),
                                    state.getTriedLetters(),
                                    state.getRemainingAttempts()
                            );
                        }
                        case WIN -> {
                            tokenStore.clear();
                            view.showGameOver(true, state.getWord());
                        }
                        case LOSE -> {
                            tokenStore.clear();
                            view.showGameOver(
                                    false,
                                    state.getRevealedWord().orElse(state.getWord())
                            );
                        }
                        case ABORTED -> {
                            tokenStore.clear();
                            view.showDisconnected("Partie interrompue");
                        }
                    }
                } else if (msg instanceof ChatMessage chat) {
                    view.appendChat(chat.getPlayerName(), chat.getText());
                } else if (msg instanceof ErrorMessage error) {
                    if (error.getCode() == MessageError.UNKOWN_SESSION) {
                        tokenStore.clear();
                        sessionIdRef.set(null);
                        view.setTokenInfo("-");
                    }
                    view.showError(error.getCode() + " : " + error.getMessage());
                } else if (msg instanceof TimerMessage timer) {
                    view.showTimer(timer.getRemainingSeconds());
                } else if (msg instanceof UIStateMessage uiState) {
                    view.applyUIState(
                            uiState.isKeyboardEnabled(),
                            uiState.isChatEnabled(),
                            uiState.isNewGameEnabled(),
                            uiState.isCreateRoomEnabled(),
                            uiState.isJoinRoomEnabled(),
                            uiState.isResumeEnabled(),
                            uiState.isQuitGameEnabled(),
                            uiState.getScreen()
                    );
                }
            } catch (Exception e) {
                view.showError(e.getMessage());
            }
        }

        @Override
        public void onDisconnected(Throwable cause) {
            if (intentionalQuit.get()) {
                return;
            }
            String reason = (cause != null && cause.getMessage() != null)
                    ? cause.getMessage()
                    : "Serveur déconnecté";
            view.showDisconnected(reason);
        }
    };

    public GameController(SwingView view) {
        this.view = view;
        loadSavedSession();
    }

    private void loadSavedSession() {
        TokenStore.SavedSession s = tokenStore.load();
        if (s != null) {
            hostRef.set(s.host);
            portRef.set(s.port);
            playerNameRef.set(s.playerName);
            sessionIdRef.set(s.token);
            view.prefillConnection(s.host, s.port, s.playerName, s.token);
        }
    }

    @Override
    public void onConnect(String host, int port, String playerName) {
        intentionalQuit.set(false);
        hostRef.set(host);
        portRef.set(port);
        playerNameRef.set(playerName);

        String savedToken = null;
        TokenStore.SavedSession s = tokenStore.load();
        if (s != null && s.host.equals(host) && s.port == port && s.playerName.equals(playerName)) {
            savedToken = s.token;
        }
        final String tokenToSend = savedToken;
        sessionIdRef.set(tokenToSend);
        view.showConnecting();

        TcpClient previous = clientRef.getAndSet(null);
        if (previous != null) {
            previous.close();
        }

        TcpClient client = new TcpClient(host, port, listener);
        Thread connectThread = new Thread(() -> {
            try {
                client.connect();
                System.out.println("Connecté via : " + client.getSocket().getInetAddress().getHostAddress());
                clientRef.set(client);
                view.showConnected();
                int reqId = requestCounter.getAndIncrement();
                client.sendLine(codec.encode(new HelloMessage(reqId, playerName, tokenToSend)));
            } catch (Exception e) {
                view.showError(e.getMessage());
            }
        }, "tcp-connect");
        connectThread.setDaemon(true);
        connectThread.start();
    }

    @Override
    public void onNewGame() {
        sendMessage((reqId, name) -> new NewGameMessage(reqId, name));
    }

    @Override
    public void onCreateRoom() {
        sendMessage((reqId, name) -> new CreateRoomMessage(reqId, name));
    }

    @Override
    public void onJoinRoom(String roomCode) {
        sendMessage((reqId, name) -> new JoinRoomMessage(reqId, roomCode, name));
    }

    @Override
    public void onChatMessage(String text) {
        TcpClient client = clientRef.get();
        String sessionId = sessionIdRef.get();
        String playerName = playerNameRef.get();
        if (client != null && client.isConnected() && sessionId != null && !playerName.isEmpty()) {
            int reqId = requestCounter.getAndIncrement();
            client.sendLine(codec.encode(new ChatMessage(reqId, sessionId, playerName, text)));
        }
    }

    @Override
    public void onLetter(char letter) {
        TcpClient client = clientRef.get();
        String sessionId = sessionIdRef.get();
        if (client != null && client.isConnected() && sessionId != null) {
            int reqId = requestCounter.getAndIncrement();
            client.sendLine(codec.encode(new LetterMessage(reqId, sessionId, letter)));
        }
    }

    @Override
    public void onResume() {
        onResume(hostRef.get(), portRef.get());
    }

    @Override
    public void onResume(String host, int port) {
        hostRef.set(host);
        portRef.set(port);

        String playerName = playerNameRef.get();
        String sessionId = sessionIdRef.get();
        if (playerName.isEmpty() || sessionId == null) {
            view.showError("Aucune session à reprendre");
            return;
        }

        TcpClient client = clientRef.get();
        if (client != null && client.isConnected()) {
            int reqId = requestCounter.getAndIncrement();
            client.sendLine(codec.encode(new ResumeMessage(reqId, sessionId, playerName)));
        } else {
            intentionalQuit.set(false);
            view.showConnecting();
            TcpClient newClient = new TcpClient(host, port, listener);
            Thread resumeThread = new Thread(() -> {
                try {
                    newClient.connect();
                    clientRef.set(newClient);
                    int reqId = requestCounter.getAndIncrement();
                    newClient.sendLine(codec.encode(new ResumeMessage(reqId, sessionId, playerName)));
                } catch (Exception e) {
                    view.showError(e.getMessage());
                }
            }, "tcp-resume");
            resumeThread.setDaemon(true);
            resumeThread.start();
        }
    }

    @Override
    public void onResumeWithToken(String host, int port, String playerName, String token) {
        if (playerName == null || playerName.isBlank() || token == null || token.isBlank()) {
            view.showError("Pseudo et token requis pour reprendre");
            return;
        }
        hostRef.set(host);
        portRef.set(port);
        playerNameRef.set(playerName.trim());
        sessionIdRef.set(token.trim());
        tokenStore.save(host, port, playerName.trim(), token.trim());
        onResume(host, port);
    }

    @Override
    public void onQuit() {
        intentionalQuit.set(true);
        TcpClient client = clientRef.getAndSet(null);
        String sessionId = sessionIdRef.get();
        if (client != null) {
            if (client.isConnected() && sessionId != null) {
                int reqId = requestCounter.getAndIncrement();
                client.sendLine(codec.encode(new QuitMessage(reqId, sessionId)));
            }
            client.close();
        }
        System.exit(0);
    }

    @Override
    public void onQuitGame() {
        // Envoyer un message QUIT au serveur pour quitter la partie/room sans fermer l'application
        TcpClient client = clientRef.get();
        String sessionId = sessionIdRef.getAndSet(null);
        if (client != null && client.isConnected() && sessionId != null) {
            int reqId = requestCounter.getAndIncrement();
            client.sendLine(codec.encode(new QuitMessage(reqId, sessionId)));
        }
        view.setTokenInfo("-");
        view.showConnected();
    }

    @Override
    public void onRawMessage(String rawLine) {
        TcpClient client = clientRef.get();
        if (client != null && client.isConnected()) {
            client.sendLine(rawLine);
        }
    }

    private void sendMessage(PlayerMessageFactory factory) {
        TcpClient client = clientRef.get();
        String playerName = playerNameRef.get();
        if (client != null && client.isConnected() && !playerName.isEmpty()) {
            int reqId = requestCounter.getAndIncrement();
            client.sendLine(codec.encode(factory.create(reqId, playerName)));
        }
    }

    @FunctionalInterface
    private interface PlayerMessageFactory {
        Message create(int requestId, String playerName);
    }
}