package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;

/**
 * Classe permettant au client de se présenter au serveur
 */
public class HelloMessage implements Message{
    /**
     * identifiant de la requête
     */
    private final int requestId;
    /**
     * nom du joueur
     */
    private final String playerName;
    /**
     * token optionnel pour verifier une partie en cours
     */
    private final String token;
    /**
     * indique si le serveur a trouve une session active pour ce token
     */
    private final boolean hasActiveSession;
    /**
     * identifiant de la session active (si hasActiveSession est true)
     */
    private final String sessionId;
    /**
     * type de la requête, en const car le type ne changera jamais
     */
    private static final MessageType TYPE=MessageType.HELLO;

    /**
     * Constructeur de la classe
     * @param requestId identifiant de la requête
     * @param playerName nom du joueur
     */
    public HelloMessage(int requestId, String playerName) {
        this(requestId, playerName, null, false, null);
    }

    /**
     * Constructeur avec token de reprise
     * @param requestId identifiant de la requête
     * @param playerName nom du joueur
     * @param token token de session à vérifier
     */
    public HelloMessage(int requestId, String playerName, String token) {
        this(requestId, playerName, token, false, null);
    }

    /**
     * Constructeur complet de HelloMessage
     */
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

    /**
     * Permet d'avoir le nom du joueur
     * @return le nom du joueur
     */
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

    /**
     * Permet de comparer deux HelloMessage
     * @param o l'objet à comparer
     * @return true si les HelloMessage sont identiques, false sinon
     */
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

    /**
     * Permet d'hacher un HelloMessage
     * @return l'hash du HelloMessage
     */
    @Override
    public int hashCode() {
        return Objects.hash(requestId, playerName, token, hasActiveSession, sessionId);
    }

    /**
     * Permet de convertir un HelloMessage en String
     * @return le HelloMessage en String
     */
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
