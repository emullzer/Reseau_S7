package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;


public class LetterMessage implements Message{

    private int requestId;

    private String sessionId;

    private static final MessageType TYPE=MessageType.LETTER;

    private char letter;


    public LetterMessage(int requestId, String sessionId, char letter) {
        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(sessionId==null||sessionId.isBlank()){
            throw new IllegalArgumentException("sessionId mustn't be null or empty");
        }
        if(Character.isDigit(letter)){
            throw new IllegalArgumentException("letter must not be a digit");
        }
        if(Character.isWhitespace(letter)){
            throw new IllegalArgumentException("letter must not be a whitespace");
        }
        if(!Character.isLetter(letter)){
            throw new IllegalArgumentException("letter must be a letter");
        }
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.letter = letter;
    }

    @Override
    public MessageType getType() {
        return TYPE;
    }

    @Override
    public int getRequestId() {
        return requestId;
    }

    public char getLetter() {
        return letter;
    }

    public String getSessionId() {
        return sessionId;
    }


    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        LetterMessage that = (LetterMessage) o;
        return requestId == that.requestId && sessionId == that.sessionId && letter == that.letter;
    }

    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId, letter);
    }


    @Override
    public String toString() {
        return "LetterMessage{" +
                "requestId=" + requestId +
                ", sessionId=" + sessionId +
                ", letter=" + letter +
                '}';
    }
}
