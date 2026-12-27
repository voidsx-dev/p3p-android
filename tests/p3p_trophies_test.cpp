// The trophies a save already had must not count again (games/p3p/trophies.h).
#include <cstdio>
#include <cstdlib>
#include <initializer_list>

#include "trophies.h"

#define CHECK(x) do { if (!(x)) { std::printf("line %d: %s\n", __LINE__, #x); std::exit(1); } } while (0)

int main() {
    using namespace p3p_trophies;
    uint32_t c[0x100 / 4] = {};
    c[0xc8 / 4] = 49, c[0xcc / 4] = 9, c[0xd0 / 4] = 1, c[0xd4 / 4] = 49, c[0xd8 / 4] = 99, c[0xdc / 4] = 4;
    Before b = counters(c);
    b.compendium = 49;
    for (int t = 1; t <= 35; t++) CHECK(fresh(t, b));
    CHECK(!fresh(0, b) && !fresh(36, b) && !fresh(-1, b));
    c[0xc8 / 4] = 50, c[0xcc / 4] = 10, c[0xd0 / 4] = 0x11, c[0xd4 / 4] = 50, c[0xd8 / 4] = 100, c[0xdc / 4] = 5;
    b = counters(c);
    b.compendium = 50, b.stats_maxed = true;
    for (int t : {10, 15, 20, 23, 24, 25, 30, 31}) CHECK(!fresh(t, b));
    CHECK(fresh(17, b) && fresh(19, b) && fresh(18, b) && fresh(1, b));
    b.links = 22, b.compendium = 100;
    CHECK(!fresh(17, b) && !fresh(19, b));
    CHECK(!fresh(24, Before()));  // unknown: as if it was met

    uint8_t table[kPersonas * 14] = {};
    for (int i = 200; i < kPersonas; i++) table[i * 14 + 1] = 3;  // not in the compendium
    uint64_t bits[4] = {~0ull, 0, 0, ~0ull};
    CHECK(compendium_percent(bits, table) == (64 + 8) * 100 / 200);
    bits[1] = bits[2] = ~0ull;
    CHECK(compendium_percent(bits, table) == 100);
    std::puts("trophy checks passed");
}
