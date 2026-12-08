//
// Created by emeric on 04/11/2026.
//
#pragma once
#include <cstddef>
#include <chrono>
#include <memory>
#include <string>
#include <unordered_map>
#include <vector>
#include "connexion_client.h"
#include "hangman.h"

using Clock = std::chrono::steady_clock;
constexpr std::chrono::seconds TURN_TIME{10};

struct GameSession {

    Hangman game;
    bool is_multiplayer = false;
    std::vector<std::shared_ptr<connexionClient>> clients;
    std::vector<std::string> players;
    std::size_t current_turn = 0;

    bool timer_on = false;
    Clock::time_point deadline{};
    Clock::time_point last_tick{};
    //Pour définir les request_id
    int last_rid = 1;

    explicit GameSession(Hangman g, bool multi = false)
        : game(std::move(g)), is_multiplayer(multi) {}

    void start_timer() {
        timer_on = !game.is_over();
        deadline = Clock::now() + TURN_TIME;
        last_tick = {};
    }

    void stop_timer() { timer_on = false; }

    int remaining_seconds(Clock::time_point now) const {
        if (!timer_on) return 0;
        auto left = std::chrono::duration_cast<std::chrono::seconds>(
            deadline - now + std::chrono::milliseconds(999));
        return left.count() < 0 ? 0 : static_cast<int>(left.count());
    }
};

class SessionManager {
public:
    std::string create(std::shared_ptr<connexionClient> client, const std::string& player_name);
    std::string create_room(std::shared_ptr<connexionClient> client, const std::string& player_name);
    bool join_room(const std::string& code, std::shared_ptr<connexionClient> client, const std::string& player_name, std::string& error_msg);

    /**
     * Recherche si la session est deja associee a une partie
     * @param sid ID de session
     * @return Partie en cours si elle existe, nullptr sinon
     */
    GameSession* find(const std::string& sid);

    void remove(const std::string& sid);
    std::vector<std::string> remove_client(const std::shared_ptr<connexionClient>& client);

    static std::string generate_token();
    std::vector<std::string> expired(Clock::time_point now) const;
    std::vector<std::string> due_ticks(Clock::time_point now);

private:
    std::unordered_map<std::string, GameSession> sessions_;
    int next_id_ = 1;
    std::string generate_room_code();
};