package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;



public class ResumeMessage implements Message{

    private int requestId;

    private String sessionId;

    private static final MessageType TYPE=MessageType.RESUME;

    String playerName;


    public ResumeMessage(int requestId, String sessionId, String playerName) {
        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(sessionId==null||sessionId.isBlank()){
            throw new IllegalArgumentException("sessionId mustn't be null or empty");
        }
        if(playerName==null||playerName.isEmpty()){
            throw new IllegalArgumentException("playerName must not be null or empty");
        }
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.playerName = playerName;
    }


    public String getSessionId() {
        return sessionId;
    }


    public String getPlayerName() {
        return playerName;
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
        ResumeMessage that = (ResumeMessage) o;
        return requestId == that.requestId && Objects.equals(sessionId, that.sessionId) && Objects.equals(playerName, that.playerName);
    }


    @Override
    public String toString() {
        return "ResumeMessage{" +
                "requestId=" + requestId +
                ", sessionId=" + sessionId +
                ", playerName='" + playerName + '\'' +
                '}';
    }


    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId, playerName);
    }
}
