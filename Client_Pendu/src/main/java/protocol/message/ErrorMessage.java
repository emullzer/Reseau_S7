package protocol.message;

import protocol.enumMessage.MessageError;
import protocol.enumMessage.MessageType;

import java.util.Objects;


public class ErrorMessage implements Message{

    private String message;

    private MessageError code;

    private int requestId;

    private static final MessageType TYPE=MessageType.ERROR;

    public ErrorMessage(String message, MessageError code, int requestId) {
        if(message==null||message.isEmpty()){
            throw new IllegalArgumentException("message must not be null or empty");
        }
        if(code==null){
            throw new IllegalArgumentException("code must be not null");
        }
        if(requestId<0||requestId==0){
            throw new IllegalArgumentException("requestId must be positive");
        }
        this.message = message;
        this.code = code;
        this.requestId = requestId;
    }

    public ErrorMessage(String message, MessageError code) {
        if(message==null||message.isEmpty()){
            throw new IllegalArgumentException("message must not be null or empty");
        }
        if(code==null){
            throw new IllegalArgumentException("code must be not null");
        }
        this.message = message;
        this.code = code;
    }


    public MessageError getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        ErrorMessage that = (ErrorMessage) o;
        return code == that.code && requestId == that.requestId && Objects.equals(message, that.message);
    }

    @Override
    public int hashCode() {
        return Objects.hash(message, code, requestId);
    }


    @Override
    public String toString() {
        return "ErrorMessage{" +
                "message='" + message + '\'' +
                ", code=" + code +
                ", requestId=" + requestId +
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
