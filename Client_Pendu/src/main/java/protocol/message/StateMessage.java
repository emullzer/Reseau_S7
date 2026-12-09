package protocol.message;

import protocol.enumMessage.MessageState;
import protocol.enumMessage.MessageType;

import java.util.List;
import java.util.Objects;
import java.util.Optional;


public class StateMessage implements Message {

    private static final MessageType TYPE = MessageType.STATE;


    private final int requestId;

    private final String sessionId;

     //statut du jeu (IN_PROGRESS, WIN, LOSE)
    private final MessageState state;

    private final String word;

    private final List<Character> triedLetters;

    private final int remainingAttempts;

    private final String revealedWord;

    private final Integer remainingSeconds;


    public StateMessage(int requestId, String sessionId, MessageState state, String word,
                        List<Character> triedLetters, int remainingAttempts, String revealedWord, Integer remainingSeconds) {
        if (requestId <= 0) {
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(sessionId==null||sessionId.isBlank()){
            throw new IllegalArgumentException("sessionId mustn't be null or empty");
        }
        if (state == null) {
            throw new IllegalArgumentException("state must not be null");
        }
        if (word == null || word.isBlank()) {
            throw new IllegalArgumentException("word must not be null or blank");
        }
        if (triedLetters == null) {
            throw new IllegalArgumentException("triedLetters must not be null");
        }
        if (remainingAttempts < 0) {
            throw new IllegalArgumentException("remainingAttempts must not be negative");
        }
        if (revealedWord != null && revealedWord.isBlank()) {
            throw new IllegalArgumentException("revealedWord must not be blank");
        }
        if (remainingSeconds != null && remainingSeconds < 0) {
            throw new IllegalArgumentException("remainingSeconds must not be negative");
        }
        this.requestId = requestId;
        this.sessionId = sessionId;
        this.state = state;
        this.word = word;
        this.triedLetters = List.copyOf(triedLetters);
        this.remainingAttempts = remainingAttempts;
        this.revealedWord = revealedWord;
        this.remainingSeconds = remainingSeconds;
    }

//sans mot révélé ni timer
    public StateMessage(int requestId, String sessionId, MessageState state, String word,
                        List<Character> triedLetters, int remainingAttempts) {
        this(requestId, sessionId, state, word, triedLetters, remainingAttempts, null, null);
    }


    //sans mot révélé mais avec timer
    public StateMessage(int requestId, String sessionId, MessageState state, String word,
                        List<Character> triedLetters, int remainingAttempts, Integer remainingSeconds) {
        this(requestId, sessionId, state, word, triedLetters, remainingAttempts, null, remainingSeconds);
    }


    public MessageState getState() {
        return state;
    }


    public String getWord() {
        return word;
    }


    public List<Character> getTriedLetters() {
        return triedLetters;
    }


    public int getRemainingAttempts() {
        return remainingAttempts;
    }


    public String getSessionId() {
        return sessionId;
    }

    //présent que si on a perdu
    public Optional<String> getRevealedWord() {
        return Optional.ofNullable(revealedWord);
    }

    //le temps restant
    public Optional<Integer> getRemainingSeconds() {
        return Optional.ofNullable(remainingSeconds);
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
        StateMessage that = (StateMessage) o;
        return requestId == that.requestId
                && sessionId == that.sessionId
                && remainingAttempts == that.remainingAttempts
                && state == that.state
                && Objects.equals(word, that.word)
                && Objects.equals(triedLetters, that.triedLetters)
                && Objects.equals(revealedWord, that.revealedWord)
                && Objects.equals(remainingSeconds, that.remainingSeconds);
    }


    @Override
    public int hashCode() {
        return Objects.hash(requestId, sessionId, state, word, triedLetters,
                remainingAttempts, revealedWord, remainingSeconds);
    }


    @Override
    public String toString() {
        return "StateMessage{" +
                "requestId=" + requestId +
                ", sessionId=" + sessionId +
                ", state=" + state +
                ", word='" + word + '\'' +
                ", triedLetters=" + triedLetters +
                ", remainingAttempts=" + remainingAttempts +
                ", revealedWord=" + revealedWord +
                ", remainingSeconds=" + remainingSeconds +
                '}';
    }
}
