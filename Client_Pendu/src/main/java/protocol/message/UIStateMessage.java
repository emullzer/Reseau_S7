package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;

/**
 * Message envoyé par le serveur pour contrôler l'interface utilisateur du client
 */
public class UIStateMessage implements Message {
    private static final MessageType TYPE = MessageType.UI_STATE;

    private final int requestId;
    private final String sessionId;
    private final boolean keyboardEnabled;
    private final boolean chatEnabled;
    private final boolean newGameEnabled;
    private final boolean createRoomEnabled;
    private final boolean joinRoomEnabled;
    private final boolean resumeEnabled;
    private final boolean quitGameEnabled;
    private final String screen; // "CONNECT" ou "GAME"

    public UIStateMessage(int requestId, String sessionId, boolean keyboardEnabled,
                          boolean chatEnabled, boolean newGameEnabled, boolean createRoomEnabled,
                          boolean joinRoomEnabled, boolean resumeEnabled, boolean quitGameEnabled, String screen) {
        if (requestId <= 0) {
            throw new IllegalArgumentException("requestId must be positive");
        }
        if (sessionId == null) {
            throw new IllegalArgumentException("sessionId mustn't be null");
        }
        if (screen == null || (!screen.equals("CONNECT") && !screen.equals("GAME"))) {
            throw new IllegalArgumentException("screen must be CONNECT or GAME");
        }

        this.requestId = requestId;
        this.sessionId = sessionId;
        this.keyboardEnabled = keyboardEnabled;
        this.chatEnabled = chatEnabled;
        this.newGameEnabled = newGameEnabled;
        this.createRoomEnabled = createRoomEnabled;
        this.joinRoomEnabled = joinRoomEnabled;
        this.resumeEnabled = resumeEnabled;
        this.quitGameEnabled = quitGameEnabled;
        this.screen = screen;
    }

    public String getSessionId() {
        return sessionId;
    }

    public boolean isKeyboardEnabled() {
        return keyboardEnabled;
    }

    public boolean isChatEnabled() {
        return chatEnabled;
    }

    public boolean isNewGameEnabled() {
        return newGameEnabled;
    }

    public boolean isCreateRoomEnabled() {
        return createRoomEnabled;
    }

    public boolean isJoinRoomEnabled() {
        return joinRoomEnabled;
    }

    public boolean isResumeEnabled() {
        return resumeEnabled;
    }

    public boolean isQuitGameEnabled() {
        return quitGameEnabled;
    }

    public String getScreen() {
        return screen;
    }

    @Override
    public MessageType getType() {
        return TYPE;
    }

    @Override
    public int getRequestId() {
        return requestId;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        UIStateMessage that = (UIStateMessage) o;
        return requestId == that.requestId
                && keyboardEnabled == that.keyboardEnabled
                && chatEnabled == that.chatEnabled
                && newGameEnabled == that.newGameEnabled
                && createRoomEnabled == that.createRoomEnabled
                && joinRoomEnabled == that.joinRoomEnabled
                && resumeEnabled == that.resumeEnabled
                && quitGameEnabled == that.quitGameEnabled
                && Objects.equals(sessionId, that.sessionId)
                && Objects.equals(screen, that.screen);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId, keyboardEnabled, chatEnabled,
                newGameEnabled, createRoomEnabled, joinRoomEnabled, resumeEnabled, quitGameEnabled, screen);
    }

    @Override
    public String toString() {
        return "UIStateMessage{" +
                "requestId=" + requestId +
                ", sessionId='" + sessionId + '\'' +
                ", keyboardEnabled=" + keyboardEnabled +
                ", chatEnabled=" + chatEnabled +
                ", newGameEnabled=" + newGameEnabled +
                ", createRoomEnabled=" + createRoomEnabled +
                ", joinRoomEnabled=" + joinRoomEnabled +
                ", resumeEnabled=" + resumeEnabled +
                ", quitGameEnabled=" + quitGameEnabled +
                ", screen='" + screen + '\'' +
                '}';
    }
}
