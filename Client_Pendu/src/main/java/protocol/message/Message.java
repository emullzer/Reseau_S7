package protocol.message;

import protocol.enumMessage.MessageType;


public interface Message {


    MessageType getType();

    int getRequestId();
}
