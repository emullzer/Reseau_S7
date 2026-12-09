package protocol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import protocol.enumMessage.MessageError;
import protocol.enumMessage.MessageState;
import protocol.enumMessage.MessageType;
import protocol.message.*;

import java.util.ArrayList;
import java.util.List;

public class MessageCodec {

    // objet mapper pour la conversion JSON en objet Java
    private final ObjectMapper mapper = new ObjectMapper();


    public String encode(Message message) {
        if (message == null) {
            throw new IllegalArgumentException("message must not be null");
        }

        ObjectNode root = mapper.createObjectNode();
        root.put("type", message.getType().name());
        root.put("request_id", message.getRequestId());

        switch (message.getType()) {
            case HELLO -> {
                HelloMessage m = (HelloMessage) message;
                ObjectNode payload = root.putObject("payload");
                payload.put("player_name", m.getPlayerName());
                if (m.getToken() != null) {
                    payload.put("token", m.getToken());
                }
                if (m.isHasActiveSession()) {
                    payload.put("has_active_session", true);
                    if (m.getSessionId() != null) {
                        payload.put("session_id", m.getSessionId());
                    }
                }
            }
            case NEW_GAME -> {
                NewGameMessage m = (NewGameMessage) message;
                root.putObject("payload").put("player_name", m.getPlayerName());
            }
            case CREATE_ROOM -> {
                CreateRoomMessage m = (CreateRoomMessage) message;
                root.putObject("payload").put("player_name", m.getPlayerName());
            }
            case JOIN_ROOM -> {
                JoinRoomMessage m = (JoinRoomMessage) message;
                root.put("session_id", m.getSessionId());
                root.putObject("payload").put("player_name", m.getPlayerName());
            }
            case LETTER -> {
                LetterMessage m = (LetterMessage) message;
                root.put("session_id", m.getSessionId());
                root.putObject("payload").put("letter", String.valueOf(m.getLetter()));
            }
            case CHAT -> {
                ChatMessage m = (ChatMessage) message;
                root.put("session_id", m.getSessionId());
                ObjectNode payload = root.putObject("payload");
                payload.put("player_name", m.getPlayerName());
                payload.put("text", m.getText());
            }
            case QUIT -> {
                QuitMessage m = (QuitMessage) message;
                root.put("session_id", m.getSessionId());
                root.putObject("payload");
            }
            case RESUME -> {
                ResumeMessage m = (ResumeMessage) message;
                root.put("session_id", m.getSessionId());
                root.putObject("payload").put("player_name", m.getPlayerName());
            }
            case STATE -> {
                StateMessage m = (StateMessage) message;
                root.put("session_id", m.getSessionId());
                ObjectNode payload = root.putObject("payload");
                payload.put("status", m.getState().name());
                payload.put("word", m.getWord());
                ArrayNode letters = payload.putArray("tried_letters");
                for (char c : m.getTriedLetters()) {
                    letters.add(String.valueOf(c));
                }
                payload.put("remaining_attempts", m.getRemainingAttempts());
                if (m.getRevealedWord().isPresent()) {
                    payload.put("revealed_word", m.getRevealedWord().get());
                }
            }
            case TIMER -> {
                TimerMessage m = (TimerMessage) message;
                root.put("session_id", m.getSessionId());
                root.putObject("payload").put("remaining_seconds", m.getRemainingSeconds());
            }
            case UI_STATE -> {
                UIStateMessage m = (UIStateMessage) message;
                root.put("session_id", m.getSessionId());
                ObjectNode payload = root.putObject("payload");
                payload.put("keyboard_enabled", m.isKeyboardEnabled());
                payload.put("chat_enabled", m.isChatEnabled());
                payload.put("new_game_enabled", m.isNewGameEnabled());
                payload.put("create_room_enabled", m.isCreateRoomEnabled());
                payload.put("join_room_enabled", m.isJoinRoomEnabled());
                payload.put("resume_enabled", m.isResumeEnabled());
                payload.put("quit_game_enabled", m.isQuitGameEnabled());
                payload.put("screen", m.getScreen());
            }
            case ERROR -> {
                ErrorMessage m = (ErrorMessage) message;
                root.put("code", m.getCode().name());
                root.put("message", m.getMessage());
            }
        }
        return root.toString();
    }


    public Message decode(String line) throws ProtocolException {
        if (line == null || line.isBlank()) {
            throw new ProtocolException("Empty message");
        }

        JsonNode root;
        try {
            root = mapper.readTree(line);
        } catch (JsonProcessingException e) {
            throw new ProtocolException("Invalid JSON", e);
        }
        if (root == null || !root.isObject()) {
            throw new ProtocolException("Message must be a JSON object");
        }

        try {
            MessageType type = MessageType.valueOf(text(root, "type"));
            return switch (type) {
                case HELLO -> decodeHello(root);
                case NEW_GAME -> decodeNewGame(root);
                case CREATE_ROOM -> decodeCreateRoom(root);
                case JOIN_ROOM -> decodeJoinRoom(root);
                case LETTER -> decodeLetter(root);
                case QUIT -> decodeQuit(root);
                case RESUME -> decodeResume(root);
                case STATE -> decodeState(root);
                case ERROR -> decodeError(root);
                case CHAT -> decodeChat(root);
                case TIMER -> decodeTimer(root);
                case UI_STATE -> decodeUIState(root);

            };
        } catch (IllegalArgumentException e) {
            throw new ProtocolException("Invalid message: " + e.getMessage(), e);
        }
    }

    private Message decodeHello(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        JsonNode p = payload(root);
        String playerName = text(p, "player_name");
        String token = p.hasNonNull("token") && p.get("token").isTextual()
                ? p.get("token").textValue() : null;
        boolean hasActiveSession = p.has("has_active_session") && p.get("has_active_session").asBoolean(false);
        String sessionId = p.hasNonNull("session_id") && p.get("session_id").isTextual()
                ? p.get("session_id").textValue() : null;
        return new HelloMessage(requestId, playerName, token, hasActiveSession, sessionId);
    }

    private Message decodeTimer(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        int remaining = integer(payload(root), "remaining_seconds");
        return new TimerMessage(requestId, sessionId, remaining);
    }

    private Message decodeNewGame(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String playerName = text(payload(root), "player_name");
        return new NewGameMessage(requestId, playerName);
    }

    private Message decodeCreateRoom(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String playerName = text(payload(root), "player_name");
        return new CreateRoomMessage(requestId, playerName);
    }

    private Message decodeJoinRoom(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        String playerName = text(payload(root), "player_name");
        return new JoinRoomMessage(requestId, sessionId, playerName);
    }

    private Message decodeLetter(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        String letter = text(payload(root), "letter");
        if (letter.length() != 1) {
            throw new ProtocolException("letter must be a single character");
        }
        return new LetterMessage(requestId, sessionId, letter.charAt(0));
    }

    private Message decodeQuit(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        return new QuitMessage(requestId, sessionId);
    }

    private Message decodeResume(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        String playerName = text(payload(root), "player_name");
        return new ResumeMessage(requestId, sessionId, playerName);
    }

    private Message decodeState(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        JsonNode payload = payload(root);

        MessageState status = MessageState.valueOf(text(payload, "status"));
        String word = text(payload, "word");
        int remaining = integer(payload, "remaining_attempts");

        JsonNode lettersNode = payload.get("tried_letters");
        if (lettersNode == null || !lettersNode.isArray()) {
            throw new ProtocolException("tried_letters must be an array");
        }
        List<Character> triedLetters = new ArrayList<>();
        for (JsonNode item : lettersNode) {
            if (!item.isTextual() || item.textValue().length() != 1) {
                throw new ProtocolException("tried_letters must be a single character");
            }
            triedLetters.add(item.textValue().charAt(0));
        }

        String revealedWord = null;
        if (payload.hasNonNull("revealed_word")) {
            revealedWord = text(payload, "revealed_word");
        }

        Integer remainingSeconds = null;
        if (payload.hasNonNull("timer")) {
            remainingSeconds = payload.get("timer").asInt();
        }

        return new StateMessage(requestId, sessionId, status, word,
                triedLetters, remaining, revealedWord, remainingSeconds);
    }
    private Message decodeChat(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = text(root, "session_id");
        JsonNode p = payload(root);
        String playerName = text(p, "player_name");
        String text = text(p, "text");
        return new ChatMessage(requestId, sessionId, playerName, text);
    }

    private Message decodeUIState(JsonNode root) throws ProtocolException {
        int requestId = integer(root, "request_id");
        String sessionId = "";
        if (root.hasNonNull("session_id")) {
            sessionId = text(root, "session_id");
        }
        JsonNode p = payload(root);

        boolean keyboardEnabled = p.get("keyboard_enabled").asBoolean();
        boolean chatEnabled = p.get("chat_enabled").asBoolean();
        boolean newGameEnabled = p.get("new_game_enabled").asBoolean();
        boolean createRoomEnabled = p.get("create_room_enabled").asBoolean();
        boolean joinRoomEnabled = p.get("join_room_enabled").asBoolean();
        boolean resumeEnabled = p.get("resume_enabled").asBoolean();
        boolean quitGameEnabled = false;
        if (p.hasNonNull("quit_game_enabled")) {
            quitGameEnabled = p.get("quit_game_enabled").asBoolean();
        }
        String screen = text(p, "screen");

        return new UIStateMessage(requestId, sessionId, keyboardEnabled, chatEnabled,
                newGameEnabled, createRoomEnabled, joinRoomEnabled, resumeEnabled, quitGameEnabled, screen);
    }

    private Message decodeError(JsonNode root) throws ProtocolException {
        int requestId = 0;
        if (root.hasNonNull("request_id")) {
            requestId = integer(root, "request_id");
        }
        JsonNode source;
        if (root.hasNonNull("code")) {
            source = root;
        } else {
            source = payload(root);
        }
        MessageError code = MessageError.valueOf(text(source, "code"));
        String message = text(source, "message");
        return new ErrorMessage(message, code, requestId);
    }


    private JsonNode payload(JsonNode root) throws ProtocolException {
        JsonNode payload = root.get("payload");
        if (payload == null || !payload.isObject()) {
            throw new ProtocolException("payload must be a JSON object");
        }
        return payload;
    }

    //permet de faire la conversion en text pour décoder le json en string
    private String text(JsonNode node, String field) throws ProtocolException {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual()) {
            throw new ProtocolException(field + " must be a string");
        }
        return value.textValue();
    }

    //permet de faire la conversion en int pour décoder le json en int
    private int integer(JsonNode node, String field) throws ProtocolException {
        JsonNode value = node.get(field);
        if (value == null || !value.isInt()) {
            throw new ProtocolException(field + " must be an integer");
        }
        return value.intValue();
    }
}