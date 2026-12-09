package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;


public class QuitMessage implements Message{

    private int requestId;

    private String sessionId;

    private static final MessageType TYPE=MessageType.QUIT;


    public String getSessionId() {
        return sessionId;
    }


    public QuitMessage(int requestId, String sessionId) {
        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(sessionId==null||sessionId.isBlank()){
            throw new IllegalArgumentException("sessionId mustn't be null or empty");
        }
        this.requestId = requestId;
        this.sessionId = sessionId;
    }


    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        QuitMessage that = (QuitMessage) o;
        return requestId == that.requestId && sessionId == that.sessionId;
    }


    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId);
    }


    @Override
    public String toString() {
        return "QuitMessage{" +
                "requestId=" + requestId +
                ", sessionId=" + sessionId +
                '}';
    }

    @Override
    public MessageType getType() {
        return TYPE;
    }

    @Override
    public int getRequestId() {
        return requestId;
    }
}
