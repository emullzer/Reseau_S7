package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;

public class TimerMessage implements Message {
    private final int requestId;
    private final String sessionId;
    private final int remainingSeconds;
    private static final MessageType TYPE = MessageType.TIMER;

    public TimerMessage(int requestId, String sessionId, int remainingSeconds) {
        if (requestId <= 0) {
            throw new IllegalArgumentException("requestId must be positive");
        }
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId mustn't be null or empty");
        }
        if (remainingSeconds < 0) {
            throw new IllegalArgumentException("remainingSeconds must not be negative");
        }
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.remainingSeconds = remainingSeconds;
    }

    public String getSessionId() {
        return sessionId;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TimerMessage that = (TimerMessage) o;
        return requestId == that.requestId
                && remainingSeconds == that.remainingSeconds
                && Objects.equals(sessionId, that.sessionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId, remainingSeconds);
    }

    @Override
    public String toString() {
        return "TimerMessage{requestId=" + requestId
                + ", sessionId=" + sessionId
                + ", remainingSeconds=" + remainingSeconds + '}';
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