package protocol.message;

import protocol.enumMessage.MessageType;

import java.util.Objects;


public class NewGameMessage implements Message{
    //identifiant de la requête
    private int requestId;
    //nom du joueur
    private String playerName;
    //type de la requête
    private static final MessageType TYPE=MessageType.NEW_GAME;


    public NewGameMessage(int requestId, String playerName) {
        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        if(playerName==null||playerName.isEmpty()){
            throw new IllegalArgumentException("playerName must not be null or empty");
        }
        this.requestId = requestId;
        this.playerName = playerName;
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
        NewGameMessage that = (NewGameMessage) o;
        return requestId == that.requestId && Objects.equals(playerName, that.playerName);
    }


    @Override
    public int hashCode() {
        return Objects.hash(requestId, playerName);
    }


    @Override
    public String toString() {
        return "NewGameMessage{" +
                "requestId=" + requestId +
                ", playerName='" + playerName + '\'' +
                '}';
    }
}
