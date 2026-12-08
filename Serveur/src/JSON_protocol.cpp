//
// Created by emeric on 04/11/2026.
//
#include "JSON_protocol.h"
#include <algorithm>
#include <nlohmann/json.hpp>

using json = nlohmann::json;

constexpr const char* ERR_INVALID_MESSAGE = "INVALID_MESSAGE";
constexpr const char* ERR_INVALID_LETTER  = "INVALID_LETTER";
constexpr const char* ERR_INVALID_STATE   = "INVALID_STATE";
constexpr const char* ERR_UNKNOWN_SESSION = "UNKOWN_SESSION";
constexpr const char* ERR_ALREADY_USED       = "ALREADY_USED";
constexpr const char* ERR_TIMEOUT            = "TIMEOUT";
constexpr const char* ERR_PLAYER_NOT_ALLOWED = "PLAYER_NOT_ALLOWED";

// États UI possibles
enum class UIScreen { CONNECT, GAME };

namespace {
bool valid_request_id(const json& in) {
    if (!in.contains("request_id")) return false;
    const json& r = in.at("request_id");
    if (!r.is_number_integer() || r < 0) return false;
    return true;
}

json create_message(const std::string& type, const json& rid) {
    json m;
    m["type"] = type;
    m["request_id"] = rid;
    m["payload"] = json::object();
    return m;
}

std::string error_reply(const json& rid, const std::string& code, const std::string& text) {
    json m = create_message("ERROR", rid);
    m["code"] = code;
    m["message"] = text;
    return m.dump();
}

std::string state_reply(const json& rid, const std::string& sid, const GameSession& session) {
    const Hangman& g = session.game;
    std::string status = g.is_won() ? "WIN" : (g.is_lost() ? "LOSE" : "IN_PROGRESS");

    json letters = json::array();
    for (char c : g.tried_letters()) letters.push_back(std::string(1, c));

    json payload;
    payload["status"] = status;
    payload["word"] = g.mask();
    payload["tried_letters"] = letters;
    payload["remaining_attempts"] = g.lives();
    if (g.is_over()) payload["revealed_word"] = g.secret();

    json m = create_message("STATE", rid);
    m["session_id"] = sid;
    m["payload"] = payload;
    return m.dump();
}

std::string timer_reply(int rid, const std::string& sid, int remaining) {
    json m = create_message("TIMER", rid);
    m["session_id"] = sid;
    m["payload"]["remaining_seconds"] = remaining;
    return m.dump();
}

std::string ui_state_reply(int rid, const std::string& sid, bool keyboard_enabled, bool chat_enabled,
                            bool new_game_enabled, bool create_room_enabled, bool join_room_enabled,
                            bool resume_enabled, bool quit_game_enabled, UIScreen screen) {
    json m = create_message("UI_STATE", rid);
    m["session_id"] = sid;
    m["payload"]["keyboard_enabled"] = keyboard_enabled;
    m["payload"]["chat_enabled"] = chat_enabled;
    m["payload"]["new_game_enabled"] = new_game_enabled;
    m["payload"]["create_room_enabled"] = create_room_enabled;
    m["payload"]["join_room_enabled"] = join_room_enabled;
    m["payload"]["resume_enabled"] = resume_enabled;
    m["payload"]["quit_game_enabled"] = quit_game_enabled;
    m["payload"]["screen"] = (screen == UIScreen::GAME) ? "GAME" : "CONNECT";
    return m.dump();
}

void broadcast(GameSession& session, const std::string& msg) {
    for (auto& c : session.clients) {
        if (c && c->valid()) {
            c->send_line(msg);
        }
    }
}

std::string str_field(const json& obj, const char* key) {
    if (obj.contains(key) && obj[key].is_string()) return obj[key].get<std::string>();
    return "";
}

bool player_in_session(const GameSession& session, const std::string& name) {
    if (session.players.empty() || name.empty()) return true;
    return std::find(session.players.begin(), session.players.end(), name) != session.players.end();
}

std::string normalize_sid(std::string sid) {
    if (sid.size() == 4) {
        for (char& c : sid) c = static_cast<char>(toupper(static_cast<unsigned char>(c)));
    }
    return sid;
}

void notify_room_paused(GameSession& session, const std::string& sid) {
    json chat = create_message("CHAT", session.last_rid);
    chat["session_id"] = sid;
    chat["payload"]["player_name"] = "Serveur";
    chat["payload"]["text"] = "Un joueur a quitte la room. Partie en pause en attendant sa reconnexion.";
    broadcast(session, chat.dump());
    broadcast(session, ui_state_reply(session.last_rid, sid, false, true, false, false, false, false, true, UIScreen::GAME));
}

} // namespace

void JSONProtocol::handle(const std::string& line, const std::shared_ptr<connexionClient>& sender) {
    json rid = nullptr;
    json in;
    try {
        in = json::parse(line);
    } catch (const json::parse_error&) {
        sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "JSON invalide"));
        return;
    }
    if (!in.is_object()) {
        sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "objet JSON attendu"));
        return;
    }
    if (!valid_request_id(in)) {
        sender->send_line(error_reply(nullptr, ERR_INVALID_MESSAGE, "request_id manquant ou invalide"));
        return;
    }
    if (in.contains("request_id")) rid = in["request_id"];
    if (!in.contains("type") || !in["type"].is_string()) {
        sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "champ type manquant"));
        return;
    }

    const std::string type = in["type"].get<std::string>();
    const std::string sid = str_field(in, "session_id");
    json payload = (in.contains("payload") && in["payload"].is_object())
                       ? in["payload"] : json::object();

    if (type == "HELLO") {
        std::string name = str_field(payload, "player_name");
        if (name.empty()) {
            sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "player_name manquant"));
            return;
        }
        std::string token = normalize_sid(str_field(payload, "token"));
        bool can_resume = false;
        if (!token.empty()) {
            GameSession* existing = sessions_.find(token);
            if (existing && !existing->game.is_over() && player_in_session(*existing, name)) {
                can_resume = true;
            }
        }
        json m = create_message("HELLO", rid);
        m["payload"]["player_name"] = name;
        m["payload"]["has_active_session"] = can_resume;
        if (can_resume) {
            m["payload"]["session_id"] = token;
        }
        sender->send_line(m.dump());
        // Envoyer l'UI_STATE pour afficher l'écran GAME avec tous les boutons activés (+ Reprendre si session active)
        sender->send_line(ui_state_reply(rid.get<int>(), can_resume ? token : "", true, false, true, true, true, can_resume, false, UIScreen::GAME));
        return;
    }

    if (type == "NEW_GAME") {
        std::string name = str_field(payload, "player_name");
        std::string nsid = sessions_.create(sender, name);
        GameSession* session = sessions_.find(nsid);

        session->last_rid = rid.get<int>();
        session->start_timer();
        sender->send_line(state_reply(rid, nsid, *session));
        // Envoyer l'UI_STATE : clavier activé, chat activé, autres boutons désactivés, quitter la partie activé, écran GAME
        broadcast(*session, ui_state_reply(rid.get<int>(), nsid, true, true, false, false, false, false, true, UIScreen::GAME));
        return;
    }
    if (type == "CHAT") {
        GameSession* session = sessions_.find(sid);
        if (!session) {
            sender->send_line(error_reply(rid, ERR_UNKNOWN_SESSION, "Session inconnue"));
            return;
        }
        std::string name = str_field(payload, "player_name");
        std::string text = str_field(payload, "text");
        if (text.empty()) {
            sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "Message vide"));
            return;
        }

        json m = create_message("CHAT", rid);
        m["session_id"] = sid;
        m["payload"]["player_name"] = name.empty() ? "Joueur" : name;
        m["payload"]["text"] = text;

        broadcast(*session, m.dump());
        return;
    }

    if (type == "CREATE_ROOM") {
        std::string name = str_field(payload, "player_name");
        if (name.empty()) {
            sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "player_name manquant"));
            return;
        }
        std::string code = sessions_.create_room(sender, name);
        sessions_.find(code)->last_rid = rid.get<int>();
        sender->send_line(state_reply(rid, code, *sessions_.find(code)));
        // Envoyer l'UI_STATE : clavier désactivé (en attente), chat activé, quitter la partie désactivé
        broadcast(*sessions_.find(code), ui_state_reply(rid.get<int>(), code, false, true, false, false, false, false, false, UIScreen::GAME));
        return;
    }

    if (type == "JOIN_ROOM") {
        std::string name = str_field(payload, "player_name");
        std::string code = sid;
        for (char& c : code) c = static_cast<char>(toupper(static_cast<unsigned char>(c)));

        std::string err;
        if (!sessions_.join_room(code, sender, name, err)) {
            sender->send_line(error_reply(rid, ERR_UNKNOWN_SESSION, err));
            return;
        }
        GameSession* session = sessions_.find(code);
        session->last_rid = rid.get<int>();
        bool can_play = session->clients.size() >= 2;
        if (can_play) {
            session->start_timer();
        } else {
            session->stop_timer();
        }
        broadcast(*session, state_reply(rid, code, *session));
        // Envoyer l'UI_STATE : clavier activé seulement si 2 joueurs présents, chat activé, quitter la partie activé seulement si jeu en cours
        broadcast(*session, ui_state_reply(rid.get<int>(), code, can_play, true, false, false, false, false, can_play, UIScreen::GAME));
        return;
    }

    if (type == "QUIT") {
        std::string lookup_sid = normalize_sid(sid);
        GameSession* session = sessions_.find(lookup_sid);
        if (!session) {
            sender->send_line(error_reply(rid, ERR_UNKNOWN_SESSION, "Session inconnue"));
            return;
        }
        auto& clients = session->clients;
        std::size_t before = clients.size();
        clients.erase(std::remove(clients.begin(), clients.end(), sender), clients.end());
        bool removed = clients.size() < before;
        if (clients.empty()) {
            session->stop_timer();
            if (session->game.is_over()) {
                sessions_.remove(lookup_sid);
            }
        } else if (removed && session->is_multiplayer && clients.size() < 2) {
            session->stop_timer();
            if (session->current_turn >= clients.size()) session->current_turn = 0;
            notify_room_paused(*session, lookup_sid);
        }
        // Envoyer UI_STATE au client pour retourner au menu (tous les boutons activés, clavier désactivé)
        sender->send_line(ui_state_reply(rid.get<int>(), lookup_sid, false, false, true, true, true, false, false, UIScreen::GAME));
        return;
    }

    if (type == "RESUME") {
        std::string lookup_sid = normalize_sid(sid);
        GameSession* session = sessions_.find(lookup_sid);
        if (!session) {
            sender->send_line(error_reply(rid, ERR_UNKNOWN_SESSION, "session inconnue"));
            return;
        }
        if (session->game.is_over()) {
            sender->send_line(error_reply(rid, ERR_INVALID_STATE, "partie terminee"));
            if (session->clients.empty()) {
                sessions_.remove(lookup_sid);
            }
            return;
        }
        std::string name = str_field(payload, "player_name");
        if (!player_in_session(*session, name)) {
            sender->send_line(error_reply(rid, ERR_PLAYER_NOT_ALLOWED, "Joueur non autorise pour cette session"));
            return;
        }

        if (!session->is_multiplayer) {
            session->clients.clear();
            session->clients.push_back(sender);
        } else {
            if (std::find(session->clients.begin(), session->clients.end(), sender) == session->clients.end()) {
                if (session->clients.size() >= 2) {
                    sender->send_line(error_reply(rid, ERR_INVALID_STATE, "Cette room est deja pleine"));
                    return;
                }
                session->clients.push_back(sender);
            }
        }

        session->last_rid = rid.get<int>();
        bool can_play = !session->is_multiplayer || session->clients.size() >= 2;
        if (can_play) {
            session->start_timer();
        } else {
            session->stop_timer();
        }

        json state_msg = json::parse(state_reply(rid, lookup_sid, *session));
        if (session->timer_on) {
            state_msg["payload"]["timer"] = session->remaining_seconds(Clock::now());
        }

        std::string ui_msg = ui_state_reply(rid.get<int>(), lookup_sid, can_play, true, false, false, false, false, can_play, UIScreen::GAME);
        if (session->is_multiplayer) {
            broadcast(*session, state_msg.dump());
            broadcast(*session, ui_msg);
        } else {
            sender->send_line(state_msg.dump());
            sender->send_line(ui_msg);
        }
        return;
    }

    if (type == "LETTER") {
        GameSession* session = sessions_.find(sid);
        if (!session) {
            sender->send_line(error_reply(rid, ERR_UNKNOWN_SESSION, "session inconnue"));
            return;
        }
        if (session->game.is_over()) {
            sender->send_line(error_reply(rid, ERR_INVALID_STATE, "partie terminee"));
            return;
        }

        if (session->is_multiplayer) {
            if (session->clients.size() < 2) {
                sender->send_line(error_reply(rid, ERR_INVALID_STATE, "En attente d'un deuxieme joueur"));
                return;
            }
            if (session->clients[session->current_turn] != sender) {
                sender->send_line(error_reply(rid, ERR_INVALID_STATE, "Ce n'est pas ton tour"));
                return;
            }
        }

        std::string letter = str_field(payload, "letter");
        if (letter.size() != 1) {
            sender->send_line(error_reply(rid, ERR_INVALID_LETTER, "une seule lettre attendue"));
            return;
        }

        auto r = session->game.guess(letter[0]);
        if (r == Outcome::INVALID_LETTER) {
            sender->send_line(error_reply(rid, ERR_INVALID_LETTER, "Lettre invalide (A-Z)"));
            return;
        }
        if (r == Outcome::ALREADY_USED) {
            sender->send_line(error_reply(rid, ERR_ALREADY_USED, "Lettre deja proposee"));
            return;
        }

        if (session->is_multiplayer && !session->clients.empty()) {
            session->current_turn = (session->current_turn + 1) % session->clients.size();
        }

        session->last_rid = rid.get<int>();
        if (session->game.is_over()) session->stop_timer();
        else session->start_timer();

        broadcast(*session, state_reply(rid, sid, *session));
        // Envoyer l'UI_STATE : toujours clavier et chat activés pendant la partie, quitter la partie activé seulement si jeu en cours
        bool keyboard = !session->game.is_over();
        broadcast(*session, ui_state_reply(rid.get<int>(), sid, keyboard, true, false, false, false, false, keyboard, UIScreen::GAME));
        return;
    }

    sender->send_line(error_reply(rid, ERR_INVALID_MESSAGE, "type inconnu : " + type));
}

void JSONProtocol::on_disconnect(const std::shared_ptr<connexionClient>& client) {
    for (const std::string& sid : sessions_.remove_client(client)) {
        GameSession* session = sessions_.find(sid);
        if (session) {
            notify_room_paused(*session, sid);
        }
    }
}

void JSONProtocol::check_timeouts() {
    for (const std::string& sid : sessions_.expired(Clock::now())) {
        GameSession* session = sessions_.find(sid);
        if (!session) continue;

        session->game.lose_life();
        if (session->is_multiplayer && !session->clients.empty())
            session->current_turn = (session->current_turn + 1) % session->clients.size();

        if (session->game.is_over()) session->stop_timer();
        else session->start_timer();

        json rid = session->last_rid;
        broadcast(*session, state_reply(rid, sid, *session));
        // Envoyer l'UI_STATE : désactiver le clavier si la partie est terminée, quitter la partie activé seulement si jeu en cours
        bool keyboard = !session->game.is_over();
        broadcast(*session, ui_state_reply(rid.get<int>(), sid, keyboard, true, false, false, false, false, keyboard, UIScreen::GAME));
        if (!session->game.is_over())
            broadcast(*session, error_reply(rid, ERR_TIMEOUT, "Temps ecoule : une vie en moins"));
    }
}

void JSONProtocol::tick() {
    auto now = Clock::now();
    for (const std::string& sid : sessions_.due_ticks(now)) {
        GameSession* session = sessions_.find(sid);
        if (!session) continue;

        // Envoyer l'état complet du jeu à chaque tick du timer
        // Cela inclut le mot, les lettres essayées, les essais restants, et le temps restant
        json rid = session->last_rid;
        json state_msg = json::parse(state_reply(rid, sid, *session));

        // Ajouter le temps restant au payload STATE
        state_msg["payload"]["timer"] = session->remaining_seconds(now);

        broadcast(*session, state_msg.dump());
    }
}