package controller;

import network.LineListener;
import network.TcpClient;
import protocol.MessageCodec;
import protocol.message.*;
import view.SwingView;
import view.ViewListener;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public class GameController implements ViewListener {

    private final SwingView view;
    private final MessageCodec codec = new MessageCodec();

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
                if (msg instanceof StateMessage state) {
                    String sid = state.getSessionId();
                    sessionIdRef.set(sid);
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
                        case IN_PROGRESS -> view.showState(
                                state.getWord(),
                                state.getTriedLetters(),
                                state.getRemainingAttempts()
                        );
                        case WIN -> view.showGameOver(true, state.getWord());
                        case LOSE -> view.showGameOver(
                                false,
                                state.getRevealedWord().orElse(state.getWord())
                        );
                        case ABORTED -> view.showDisconnected("Partie interrompue");
                    }
                } else if (msg instanceof ChatMessage chat) {
                    view.appendChat(chat.getPlayerName(), chat.getText());
                } else if (msg instanceof ErrorMessage error) {
                    view.showError(error.getCode() + " : " + error.getMessage());
                } else if (msg instanceof TimerMessage timer) {
                    view.showTimer(timer.getRemainingSeconds());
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
    }

    @Override
    public void onConnect(String host, int port, String playerName) {
        intentionalQuit.set(false);
        hostRef.set(host);
        portRef.set(port);
        playerNameRef.set(playerName);
        sessionIdRef.set(null);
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
                client.sendLine(codec.encode(new HelloMessage(reqId, playerName)));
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
        if (roomCode.equals(sessionIdRef.get())) {
            view.showError("Vous ne pouvez pas rejoindre votre propre room");
            return;
        }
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
        hostRef.set(host);
        portRef.set(port);
        playerNameRef.set(playerName);
        sessionIdRef.set(token);

        intentionalQuit.set(false);
        view.showConnecting();
        TcpClient newClient = new TcpClient(host, port, listener);
        Thread resumeThread = new Thread(() -> {
            try {
                newClient.connect();
                clientRef.set(newClient);
                int reqId = requestCounter.getAndIncrement();
                newClient.sendLine(codec.encode(new ResumeMessage(reqId, token, playerName)));
            } catch (Exception e) {
                view.showError(e.getMessage());
            }
        }, "tcp-resume-token");
        resumeThread.setDaemon(true);
        resumeThread.start();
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