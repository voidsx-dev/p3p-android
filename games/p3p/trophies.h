// The game's own trophies. The Switch version still counts and decides them, in one function (trophy_event), and hands the
// number of each to another that was left empty (trophy_award): the runtime listens there. Numbers and Steam's achievements
// match one to one (achievements.txt). Offsets are those of main 1.0.0, build 663052C2C7E8C357, and are used on no other.
#pragma once
#include <cstdint>

namespace p3p_trophies {

constexpr uint64_t kTextSize = 0x38d0a0;
constexpr uint64_t kEvent = 0x229f70;       // (event, value, count)
constexpr uint64_t kAward = 0x26c700;       // (trophy)
constexpr uint64_t kSavePointer = 0x70e800;  // -> the state that goes into a save
constexpr uint64_t kPersonaTable = 0x70e210;  // -> -> 256 entries of 14 bytes
constexpr uint64_t kCounters = 0x4fe8, kCompendium = 0x12cc, kCompendiumStride = 0x34;
constexpr uint64_t kStatsAlreadyMaxed = 0x22441c;  // the return address of the "already at the maximum" report
constexpr int kPersonas = 256;

struct Word {
    uint64_t at;
    uint32_t value;
};
// Enough of the code to know that it is that one.
constexpr Word kExpected[] = {{0x229f60, 0x52800022}, {0x229f64, 0x14000003}, {0x229f70, 0xa9bd7bfd}, {0x229f74, 0xa90157f6},
                              {0x26c6f0, 0x14000004}, {0x26c700, 0x2a1f03e0}, {0x26c704, 0xd65f03c0},
                              {0x1e3be0, 0xf0002948}, {0x1e3be4, 0xf9440108}, {0x1e3be8, 0x5289fd09}};

// The game's counters as they were before the event.
struct Before {
    uint32_t fusions = 0, links = 0, leads = 0, all_out = 0, weaknesses = 0, bought = 0;
    int compendium = 100;  // percent
    bool stats_maxed = false;
};

inline Before counters(const uint32_t* c) {  // c: at kCounters
    Before b;
    b.fusions = c[0xc8 / 4], b.links = c[0xcc / 4], b.leads = c[0xd0 / 4];
    b.all_out = c[0xd4 / 4], b.weaknesses = c[0xd8 / 4], b.bought = c[0xdc / 4];
    return b;
}

// The game awards a trophy each time its condition holds, also when it held before (a save from another console, say).
// True when it was not met before this event.
inline bool fresh(int trophy, const Before& b) {
    switch (trophy) {
        case 10: return b.fusions < 50;
        case 15: return !b.stats_maxed;
        case 17: return b.compendium < 100;
        case 19: return b.links < 22;
        case 20: return (b.leads & 0x11) != 0x11;
        case 23: return b.bought < 5;
        case 24: return b.compendium < 50;
        case 25: return b.links < 10;
        case 30: return b.all_out < 50;
        case 31: return b.weaknesses < 100;
        default: return trophy >= 1 && trophy <= 35;  // reported once, as it happens
    }
}

// Percent registered, as the game computes it (main+1e1a90). registered: one bit per Persona.
inline int compendium_percent(const uint64_t registered[4], const uint8_t* table) {
    int have = 0, all = 0;
    for (int i = 0; i < kPersonas; i++) {
        const uint8_t* e = table + i * 14;
        if ((registered[i / 64] >> (i % 64) & 1) && !(e[1] & 3)) have++;
        if (!((e[0] | e[1] << 8) & 0x328)) all++;
    }
    return all ? have * 100 / all : 0;
}

}  // namespace p3p_trophies
