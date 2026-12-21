// Host-side functional test of the legacy LatinIME engine (no JNI, no Android).
// Loads a real binary dictionary taken from the original app and exercises the same
// Dictionary / ProximityInfo entry points the JNI layer calls.
// Usage: engine_dictionary_test <dictionary.bin> [more.bin ...]
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <map>
#include <set>
#include <string>
#include <vector>

#include "binary_format.h"
#include "dictionary.h"
#include "proximity_info.h"

using namespace latinime;

static int gFailures = 0;
#define CHECK(cond, ...) do { if (!(cond)) { ++gFailures; printf("  FAIL: "); printf(__VA_ARGS__); printf("\n"); } } while (0)

typedef std::vector<uint16_t> Word;

static void enumerate(const uint8_t *root, int pos, Word &prefix, std::vector<std::pair<Word, int> > &out,
        size_t limit, int depth) {
    if (out.size() >= limit || depth > 40) return;
    int count = BinaryFormat::getGroupCountAndForwardPointer(root, &pos);
    for (int i = 0; i < count && out.size() < limit; ++i) {
        const uint8_t flags = BinaryFormat::getFlagsAndForwardPointer(root, &pos);
        size_t base = prefix.size();
        int32_t c = BinaryFormat::getCharCodeAndForwardPointer(root, &pos);
        prefix.push_back((uint16_t) c);
        if (flags & UnigramDictionary::FLAG_HAS_MULTIPLE_CHARS) {
            c = BinaryFormat::getCharCodeAndForwardPointer(root, &pos);
            while (c != NOT_A_CHARACTER) {
                prefix.push_back((uint16_t) c);
                c = BinaryFormat::getCharCodeAndForwardPointer(root, &pos);
            }
        }
        int freq = 0;
        if (flags & UnigramDictionary::FLAG_IS_TERMINAL) {
            freq = BinaryFormat::readFrequencyWithoutMovingPointer(root, pos);
            pos = BinaryFormat::skipFrequency(flags, pos);
            out.push_back(std::make_pair(prefix, freq));
        }
        if (BinaryFormat::hasChildrenInFlags(flags)) {
            int child = BinaryFormat::readChildrenPosition(root, flags, pos);
            enumerate(root, child, prefix, out, limit, depth + 1);
        }
        pos = BinaryFormat::skipChildrenPosAndAttributes(root, flags, pos);
        prefix.resize(base);
    }
}

static std::string utf8(const Word &w) {
    std::string s;
    for (size_t i = 0; i < w.size(); ++i) {
        uint32_t c = w[i];
        if (c < 0x80) s += (char) c;
        else if (c < 0x800) { s += (char) (0xC0 | (c >> 6)); s += (char) (0x80 | (c & 0x3F)); }
        else { s += (char) (0xE0 | (c >> 12)); s += (char) (0x80 | ((c >> 6) & 0x3F)); s += (char) (0x80 | (c & 0x3F)); }
    }
    return s;
}

static bool contains(const std::vector<Word> &list, const Word &w) {
    for (size_t i = 0; i < list.size(); ++i) if (list[i] == w) return true;
    return false;
}

static const int MAX_WORD = 48, MAX_WORDS = 16, MAX_ALT = 16, PROX = 16;  // must equal MAX_ALT, as in the original Java (MAX_PROXIMITY_CHARS_SIZE)

static std::vector<Word> suggest(Dictionary &dict, ProximityInfo &pinfo, const std::vector<std::vector<int> > &codes,
        const std::vector<int> &xs, const std::vector<int> &ys) {
    // Java always passes full-size arrays (MAX_WORD_LENGTH entries); the engine may read past the typed length.
    std::vector<int> input(MAX_WORD * MAX_ALT, 0);
    for (size_t i = 0; i < codes.size(); ++i)
        for (size_t j = 0; j < codes[i].size() && j < (size_t) MAX_ALT; ++j) input[i * MAX_ALT + j] = codes[i][j];
    std::vector<unsigned short> out(MAX_WORDS * MAX_WORD, 0);
    std::vector<int> freqs(MAX_WORDS, 0);
    std::vector<int> x(xs), y(ys);
    x.resize(MAX_WORD, 0); y.resize(MAX_WORD, 0);
    int n = dict.getSuggestions(&pinfo, x.data(), y.data(), input.data(), (int) codes.size(), 0,
            out.data(), freqs.data());
    std::vector<Word> res;
    for (int i = 0; i < n && i < MAX_WORDS; ++i) {
        Word w;
        for (int j = 0; j < MAX_WORD && out[i * MAX_WORD + j]; ++j) w.push_back(out[i * MAX_WORD + j]);
        res.push_back(w);
    }
    return res;
}

static void runDictionary(const char *path) {
    printf("== %s\n", path);
    FILE *f = fopen(path, "rb");
    if (!f) { ++gFailures; printf("  FAIL: cannot open\n"); return; }
    fseek(f, 0, SEEK_END); long size = ftell(f); fseek(f, 0, SEEK_SET);
    uint8_t *buf = (uint8_t *) malloc(size);
    if (fread(buf, 1, size, f) != (size_t) size) { ++gFailures; fclose(f); free(buf); return; }
    fclose(f);

    CHECK(BinaryFormat::detectFormat(buf) == BinaryFormat::FORMAT_VERSION_1, "dictionary magic not recognized");
    Dictionary dict(buf, (int) size, 0, 0, 2, 2, MAX_WORD, MAX_WORDS, MAX_ALT);

    // 1. Enumerate words independently of the engine's lookup code.
    std::vector<std::pair<Word, int> > words;
    Word prefix;
    enumerate(buf + NEW_DICTIONARY_HEADER_SIZE, 0, prefix, words, 400000, 0);
    printf("  enumerated %zu words, e.g. %s\n", words.size(), words.empty() ? "-" : utf8(words[0].first).c_str());
    CHECK(words.size() >= 1000, "too few words enumerated (%zu)", words.size());

    // 2. isValidWord: every enumerated word is valid, junk is not.
    int validOk = 0;
    for (size_t i = 0; i < words.size(); ++i) {
        Word w = words[i].first;
        if (dict.isValidWord(&w[0], (int) w.size())) ++validOk;
    }
    printf("  isValidWord true for %d/%zu enumerated words\n", validOk, words.size());
    CHECK(validOk == (int) words.size(), "isValidWord rejected %zu real words", words.size() - validOk);
    int junkAccepted = 0;
    for (size_t i = 0; i < 300 && i < words.size(); ++i) {
        Word w = words[i].first;
        w.push_back(0x0001); w.push_back(0x0002);
        if (dict.isValidWord(&w[0], (int) w.size())) ++junkAccepted;
    }
    CHECK(junkAccepted == 0, "isValidWord accepted %d invalid words", junkAccepted);

    // 3. Keyboard: one row, one key per distinct letter used in the sample words.
    std::set<uint16_t> letterSet;
    for (size_t i = 0; i < words.size(); ++i)
        for (size_t j = 0; j < words[i].first.size(); ++j) {
            uint16_t ch = words[i].first[j];
            if (ch >= 'A' && ch <= 'Z') continue;  // keyboards send lower-case key codes
            letterSet.insert(ch);
        }
    std::vector<uint16_t> letters(letterSet.begin(), letterSet.end());
    if (letters.size() > 120) letters.resize(120);
    const int keyW = 100, keyH = 100, nKeys = (int) letters.size();
    std::map<uint16_t, int> keyIndex;
    for (int i = 0; i < nKeys; ++i) keyIndex[letters[i]] = i;
    std::vector<uint32_t> prox(nKeys * PROX, 0);
    std::vector<int32_t> kx(nKeys), ky(nKeys, 0), kw(nKeys, keyW), kh(nKeys, keyH), kc(nKeys);
    std::vector<float> sx(nKeys), sy(nKeys, keyH / 2.0f), sr(nKeys, keyW * 0.6f);
    for (int i = 0; i < nKeys; ++i) {
        prox[i * PROX + 0] = letters[i];
        if (i > 0) prox[i * PROX + 1] = letters[i - 1];
        if (i + 1 < nKeys) prox[i * PROX + 2] = letters[i + 1];
        kx[i] = i * keyW; kc[i] = letters[i]; sx[i] = i * keyW + keyW / 2.0f;
    }
    ProximityInfo pinfo(PROX, nKeys * keyW, keyH, nKeys, 1, prox.data(), nKeys, kx.data(), ky.data(),
            kw.data(), kh.data(), kc.data(), sx.data(), sy.data(), sr.data());

    // 4. Suggestions for exact typing: the typed word must come back.
    int tested = 0, exactHit = 0, exactEcho = 0, nearHit = 0, nearTested = 0;
    for (size_t i = 0; i < words.size() && tested < 400; i += 7) {
        const Word &w = words[i].first;
        if (w.size() < 3 || w.size() > 12) continue;
        bool ok = true;
        for (size_t j = 0; j < w.size(); ++j) if (!keyIndex.count(w[j])) ok = false;
        if (!ok) continue;
        std::vector<std::vector<int> > codes; std::vector<int> xs, ys;
        for (size_t j = 0; j < w.size(); ++j) {
            int k = keyIndex[w[j]];
            std::vector<int> row;
            for (int p = 0; p < PROX; ++p) if (prox[k * PROX + p]) row.push_back(prox[k * PROX + p]);
            codes.push_back(row); xs.push_back(kx[k] + keyW / 2); ys.push_back(keyH / 2);
        }
        ++tested;
        std::vector<Word> got = suggest(dict, pinfo, codes, xs, ys);
        // Engine contract (AOSP): the exactly typed word is NOT returned (the Java layer adds it as
        // the first candidate). Completions / corrections must still be offered for most words.
        if (contains(got, w)) ++exactEcho;
        if (!got.empty()) ++exactHit;
        if (getenv("ENGINE_TEST_VERBOSE") && tested < 4) {
            printf("  miss: %s ->", utf8(w).c_str());
            for (size_t g = 0; g < got.size(); ++g) printf(" %s", utf8(got[g]).c_str());
            printf("\n");
        }

        // Same word with one mistyped letter replaced by its neighbour key (typo correction).
        if (w.size() >= 5) {
            size_t pos = w.size() / 2;
            int k = keyIndex[w[pos]];
            int nk = (k + 1 < nKeys) ? k + 1 : k - 1;
            std::vector<std::vector<int> > c2 = codes; std::vector<int> x2 = xs;
            std::vector<int> row;
            row.push_back(letters[nk]); row.push_back(letters[k]);
            c2[pos] = row; x2[pos] = kx[nk] + keyW / 2;
            ++nearTested;
            if (contains(suggest(dict, pinfo, c2, x2, ys), w)) ++nearHit;
        }
    }
    printf("  exact typing: %d/%d produced candidates; typed word echoed %d times (expected 0)\n", exactHit, tested, exactEcho);
    printf("  neighbour-key typo: %d/%d corrected to the intended word\n", nearHit, nearTested);
    CHECK(tested >= 50, "not enough testable words (%d)", tested);
    CHECK(exactEcho == 0, "engine echoed the typed word %d times", exactEcho);
    CHECK(exactHit * 100 >= tested * 60, "exact-typing candidate rate below 60%%");
    CHECK(nearTested == 0 || nearHit * 100 >= nearTested * 90, "typo correction below 90%%");

    // 5. Bigrams must not crash and must respect output limits.
    if (dict.getDict()) {
        std::vector<unsigned short> outB(MAX_WORDS * MAX_WORD, 0);
        std::vector<int> fB(MAX_WORDS, 0), noCodes(MAX_ALT, 0);
        int bigramTotal = 0;
        for (size_t i = 0; i < words.size() && i < 500; ++i) {
            Word w = words[i].first;
            int n = dict.getBigrams(&w[0], (int) w.size(), noCodes.data(), 0, outB.data(), fB.data(), MAX_WORD, MAX_WORDS, MAX_ALT);
            CHECK(n >= 0 && n <= MAX_WORDS, "bigram count out of range: %d", n);
            bigramTotal += n;
        }
        printf("  bigram lookups completed (%d results over 500 words)\n", bigramTotal);
    }
    free(buf);
}

int main(int argc, char **argv) {
    if (argc < 2) { printf("usage: %s dict.bin...\n", argv[0]); return 2; }
    for (int i = 1; i < argc; ++i) runDictionary(argv[i]);
    printf(gFailures ? "RESULT: FAILED (%d)\n" : "RESULT: PASSED\n", gFailures);
    return gFailures ? 1 : 0;
}
