package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;


public class HelloMessage implements Message{

    private final int requestId;

    private final String playerName;

    private final String token;

    private final boolean hasActiveSession;

    private final String sessionId;

    private static final MessageType TYPE=MessageType.HELLO;


    public HelloMessage(int requestId, String playerName) {
        this(requestId, playerName, null, false, null);
    }


    public HelloMessage(int requestId, String playerName, String token) {
        this(requestId, playerName, token, false, null);
    }


    public HelloMessage(int requestId, String playerName, String token,
                        boolean hasActiveSession, String sessionId) {

        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(playerName==null||playerName.isEmpty()){
            throw new IllegalArgumentException("playerName must not be null or empty");
        }
        this.requestId = requestId;
        this.playerName = playerName;
        this.token = (token != null && !token.isBlank()) ? token : null;
        this.hasActiveSession = hasActiveSession;
        this.sessionId = (sessionId != null && !sessionId.isBlank()) ? sessionId : null;
    }


    public String getPlayerName() {
        return playerName;
    }

    public String getToken() {
        return token;
    }

    public boolean isHasActiveSession() {
        return hasActiveSession;
    }

    public String getSessionId() {
        return sessionId;
    }

    @Override
    public int getRequestId() {
        return requestId;
    }

    @Override
    public MessageType getType() {
        return TYPE;
    }


    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        HelloMessage that = (HelloMessage) o;
        return requestId == that.requestId
                && hasActiveSession == that.hasActiveSession
                && Objects.equals(playerName, that.playerName)
                && Objects.equals(token, that.token)
                && Objects.equals(sessionId, that.sessionId);
    }


    @Override
    public int hashCode() {
        return Objects.hash(requestId, playerName, token, hasActiveSession, sessionId);
    }


    @Override
    public String toString() {
        return "HelloMessage{" +
                "requestId=" + requestId +
                ", playerName='" + playerName + '\'' +
                ", token='" + token + '\'' +
                ", hasActiveSession=" + hasActiveSession +
                ", sessionId='" + sessionId + '\'' +
                '}';
    }
}
