// Run on Linux: c++ -std=c++17 -Wall -Wextra -Werror native/tests/launcher_resolver_test.cpp -o resolver-test && ./resolver-test
// The resolver reads ARM64 instructions as data; no ARM64 host is required.
#include "../launcher_cs_resolver.cpp"
#include <array>
#include <cassert>
#include <cstdio>

using namespace micts_launcher;

struct Fixture {
    std::array<uint8_t, 8192> bytes{};
    ElfView view{};
    RequiredImports imports{0x1800, 0, 0};
    Fixture() {
        view.base = bytes.data();
        view.load_count = 1;
        view.loads[0] = {0, bytes.size(), PF_R | PF_X};
        view.image_span = bytes.size();
        word(0x1000, 0x90000010); // adrp x16, current page
        word(0x1004, 0xf9440211); // ldr x17, [x16, #0x800]
        word(0x1008, 0x91200210); // add x16, x16, #0x800
        word(0x100c, 0xd61f0220); // br x17; GOT slot = 0x1800
    }
    void word(uintptr_t at, uint32_t value) { memcpy(bytes.data() + at, &value, 4); }
    void call(uintptr_t at, uintptr_t to) {
        word(at, 0x94000000 | (static_cast<uint32_t>((int64_t(to) - int64_t(at)) / 4) & 0x03ffffff));
    }
    void modern(uintptr_t at, bool external) {
        const uint32_t prologue[] = {0xd10183ff, 0xa9047bfd, 0xa9054ff4, 0x910103fd};
        memcpy(bytes.data() + at, prologue, sizeof(prologue));
        word(at + 0x14, 0x2a0103f3); word(at + 0x18, 0xaa0003f4); word(at + 0x74, 0xf9400288);
        if (external) {
            const uint32_t tail[] = {0xb4000008, 0xf9400689, 0x2a1303e1, 0xf940092a,
                0xf9401529, 0xd100054a, 0x927ced4a, 0x8b0a0108, 0x91004100, 0xd63f0120};
            memcpy(bytes.data() + at + 0x78, tail, sizeof(tail));
            word(at + 0xa4, 0x36000013); call(at + 0xa8, 0x1400);
            word(at + 0xac, 0xb4000000); call(at + 0xb0, 0x1000);
        } else {
            const uint32_t tail[] = {0x52800029, 0x91004108, 0x089ffd09, 0xf9400688,
                0xb4000008, 0xf9400a89, 0x2a1303e1, 0xf940092a, 0xf9401529,
                0xd100054a, 0x927ced4a, 0x8b0a0108, 0x91004100, 0xd63f0120};
            memcpy(bytes.data() + at + 0x78, tail, sizeof(tail));
            call(at + 0xb8, 0x1400); word(at + 0xbc, 0xb4000000); call(at + 0xc0, 0x1000);
        }
    }
    void legacy(uintptr_t at) {
        const uint32_t prologue[] = {0xd102c3ff, 0xa9097bfd, 0xa90a4ff4, 0x910243fd};
        memcpy(bytes.data() + at, prologue, sizeof(prologue));
        word(at + 0x14, 0xaa0003f3); word(at + 0x58, 0x2a0103f4);
        const uint32_t tail[] = {0xd63f0100, 0x2a1403e1, 0xf9400268, 0x52800029,
            0x91004108, 0x089ffd09, 0xf9400668, 0xb4000008, 0xf9400a69, 0xf940092a,
            0xf9401529, 0xd100054a, 0x927ced4a, 0x8b0a0108, 0x91004100, 0xd63f0120};
        memcpy(bytes.data() + at + 0xe0, tail, sizeof(tail));
        call(at + 0x134, 0x1400); word(at + 0x138, 0xb4000000); call(at + 0x13c, 0x1000);
    }
};

int main() {
    for (int layout = 0; layout < 3; ++layout) {
        Fixture f;
        if (layout == 0) f.legacy(0x200); else f.modern(0x200, layout == 2);
        uintptr_t handler = 0; bool external = true; uint32_t count = 0;
        assert(ResolveLongPress(f.view, f.imports, &handler, &external, &count));
        assert(handler == 0x200 && count == 1 && external == (layout == 2));
        // A lookalike with the wrong imported fallback must fail closed.
        f.imports.bundle_drop = 0x1808;
        assert(!ResolveLongPress(f.view, f.imports, &handler, &external, &count));
        assert(count == 0);
    }
    Fixture ambiguous;
    ambiguous.modern(0x200, true); ambiguous.modern(0x500, false);
    uintptr_t handler = 0; bool external = false; uint32_t count = 0;
    assert(!ResolveLongPress(ambiguous.view, ambiguous.imports, &handler, &external, &count));
    assert(count == 2);
    Fixture damaged; damaged.modern(0x200, true); damaged.word(0x200 + 0x9c, 0);
    assert(!ResolveLongPress(damaged.view, damaged.imports, &handler, &external, &count));
    damaged.modern(0x200, true); damaged.view.loads[0].flags = PF_R;
    assert(!ResolveLongPress(damaged.view, damaged.imports, &handler, &external, &count));
    std::puts("PASS: legacy, captured, external; wrong imports, ambiguous, damaged and non-executable rejected");
}
