import type { LatinImeCandidate } from '../types';

/**
 * Browser reader for AOSP LatinIME Format v1 binary dictionaries (magic 0x78B1).
 * Loads the repository's authentic raw_en_binary.dict and raw-en_en_binary.dict
 * directly over HTTP and supports prefix, proximity-typo, and bigram suggestions.
 */

const MAGIC_NUMBER = 0x78b1;
const ROOT_OFFSET = 5;
const MINIMAL_ONE_BYTE_CHAR = 0x20;
const CHAR_ARRAY_TERMINATOR = 0x1f;

const MASK_GROUP_ADDRESS_TYPE = 0xc0;
const FLAG_GROUP_ADDRESS_TYPE_ONEBYTE = 0x40;
const FLAG_GROUP_ADDRESS_TYPE_TWOBYTES = 0x80;
const FLAG_GROUP_ADDRESS_TYPE_THREEBYTES = 0xc0;
const FLAG_HAS_MULTIPLE_CHARS = 0x20;
const FLAG_IS_TERMINAL = 0x10;
const FLAG_HAS_BIGRAMS = 0x04;

const FLAG_ATTRIBUTE_HAS_NEXT = 0x80;
const FLAG_ATTRIBUTE_OFFSET_NEGATIVE = 0x40;
const MASK_ATTRIBUTE_FREQUENCY = 0x0f;
const MASK_ATTRIBUTE_ADDRESS_TYPE = 0x30;
const FLAG_ATTRIBUTE_ADDRESS_TYPE_ONEBYTE = 0x10;
const FLAG_ATTRIBUTE_ADDRESS_TYPE_TWOBYTES = 0x20;
const FLAG_ATTRIBUTE_ADDRESS_TYPE_THREEBYTES = 0x30;

const MAX_DEPTH = 48;

interface NodeGroup {
  startPos: number;
  flags: number;
  chars: number[];
  freq: number;
  childrenPos: number;
  attributesPos: number;
  nextPos: number;
}

function readCharCode(data: Uint8Array, pos: number): { code: number; next: number } {
  const byte = data[pos];
  if (byte < MINIMAL_ONE_BYTE_CHAR) {
    if (byte === CHAR_ARRAY_TERMINATOR) {
      return { code: -1, next: pos + 1 };
    }
    if (pos + 2 >= data.length) {
      return { code: -1, next: data.length };
    }
    return {
      code: (byte << 16) + (data[pos + 1] << 8) + data[pos + 2],
      next: pos + 3,
    };
  }
  return { code: byte, next: pos + 1 };
}

function skipAttributes(data: Uint8Array, pos: number): number {
  let cursor = pos;
  let guard = 0;
  while (cursor < data.length && guard < 1024) {
    guard += 1;
    const flags = data[cursor++];
    const addrSize = (flags & MASK_ATTRIBUTE_ADDRESS_TYPE) >> 4;
    cursor += addrSize;
    if ((flags & FLAG_ATTRIBUTE_HAS_NEXT) === 0) break;
  }
  return cursor;
}

function readChildrenPosition(data: Uint8Array, flags: number, pos: number): { childPos: number; next: number } {
  const addrType = flags & MASK_GROUP_ADDRESS_TYPE;
  if (addrType === FLAG_GROUP_ADDRESS_TYPE_ONEBYTE) {
    const offset = data[pos];
    return { childPos: pos + offset, next: pos + 1 };
  }
  if (addrType === FLAG_GROUP_ADDRESS_TYPE_TWOBYTES) {
    const offset = (data[pos] << 8) + data[pos + 1];
    return { childPos: pos + offset, next: pos + 2 };
  }
  if (addrType === FLAG_GROUP_ADDRESS_TYPE_THREEBYTES) {
    const offset = (data[pos] << 16) + (data[pos + 1] << 8) + data[pos + 2];
    return { childPos: pos + offset, next: pos + 3 };
  }
  return { childPos: -1, next: pos };
}

function readGroup(data: Uint8Array, startPos: number): NodeGroup | null {
  if (startPos < 0 || startPos >= data.length) return null;
  let pos = startPos;
  const flags = data[pos++];
  const chars: number[] = [];

  const first = readCharCode(data, pos);
  pos = first.next;
  if (first.code <= 0) return null;
  chars.push(first.code);

  if (flags & FLAG_HAS_MULTIPLE_CHARS) {
    let guard = 0;
    while (pos < data.length && guard < MAX_DEPTH) {
      guard += 1;
      const ch = readCharCode(data, pos);
      pos = ch.next;
      if (ch.code <= 0) break;
      chars.push(ch.code);
    }
  }

  let freq = -1;
  if (flags & FLAG_IS_TERMINAL) {
    if (pos >= data.length) return null;
    freq = data[pos++];
  }

  const { childPos, next: afterChild } = readChildrenPosition(data, flags, pos);
  pos = afterChild;

  const attributesPos = (flags & FLAG_HAS_BIGRAMS) !== 0 ? pos : -1;
  if (attributesPos >= 0) {
    pos = skipAttributes(data, pos);
  }

  return {
    startPos,
    flags,
    chars,
    freq,
    childrenPos: childPos,
    attributesPos,
    nextPos: pos,
  };
}

function codesToString(codes: number[]): string {
  return String.fromCodePoint(...codes);
}

class BinaryDictionaryReader {
  private readonly data: Uint8Array;

  constructor(buffer: ArrayBuffer) {
    this.data = new Uint8Array(buffer);
    if (this.data.length < 6) {
      throw new Error('Dictionary file is too small.');
    }
    const magic = (this.data[0] << 8) + this.data[1];
    if (magic !== MAGIC_NUMBER) {
      throw new Error('Unsupported binary dictionary magic header.');
    }
  }

  private getTerminalGroup(word: string): NodeGroup | null {
    const target = word.toLowerCase();
    if (!target) return null;
    let nodePos = ROOT_OFFSET;
    let wordPos = 0;

    for (let depth = 0; depth < MAX_DEPTH; depth += 1) {
      if (nodePos < 0 || nodePos >= this.data.length) return null;
      const count = this.data[nodePos++];
      let matchedGroup: NodeGroup | null = null;
      let cursor = nodePos;

      for (let i = 0; i < count; i += 1) {
        const group = readGroup(this.data, cursor);
        if (!group) return null;
        cursor = group.nextPos;

        if (String.fromCodePoint(group.chars[0]).toLowerCase() === target[wordPos]) {
          // Check remaining chars in multi-char group
          let ok = true;
          for (let j = 0; j < group.chars.length; j += 1) {
            const idx = wordPos + j;
            if (idx >= target.length) {
              ok = false;
              break;
            }
            if (String.fromCodePoint(group.chars[j]).toLowerCase() !== target[idx]) {
              ok = false;
              break;
            }
          }
          if (ok) {
            matchedGroup = group;
            break;
          }
        }
      }

      if (!matchedGroup) return null;
      wordPos += matchedGroup.chars.length;
      if (wordPos === target.length) {
        return (matchedGroup.flags & FLAG_IS_TERMINAL) !== 0 ? matchedGroup : null;
      }
      if (matchedGroup.childrenPos < 0) return null;
      nodePos = matchedGroup.childrenPos;
    }
    return null;
  }

  private getWordAtAddress(address: number): string {
    const target = address - ROOT_OFFSET;
    if (target < 0) return '';
    let pos = ROOT_OFFSET;
    const out: number[] = [];

    for (let loop = MAX_DEPTH; loop > 0; loop -= 1) {
      if (pos < 0 || pos >= this.data.length) return '';
      const count = this.data[pos++];
      let lastCandidateStart = 0;
      let descended = false;

      for (let i = count; i > 0; i -= 1) {
        const group = readGroup(this.data, pos);
        if (!group) return '';
        const groupStartRel = group.startPos - ROOT_OFFSET;
        if (groupStartRel === target) {
          out.push(...group.chars);
          return codesToString(out);
        }
        const hasChildren = group.childrenPos >= 0;
        const childRel = hasChildren ? group.childrenPos - ROOT_OFFSET : -1;
        let found = false;
        if (hasChildren) {
          if (childRel > target) {
            found = true;
          } else if (i <= 1) {
            lastCandidateStart = group.startPos;
            found = true;
          }
        } else {
          found = i <= 1;
        }

        if (found) {
          if (lastCandidateStart !== 0) {
            const parentGroup = readGroup(this.data, lastCandidateStart);
            if (!parentGroup || parentGroup.childrenPos < 0) return '';
            out.push(...parentGroup.chars);
            pos = parentGroup.childrenPos;
            descended = true;
            break;
          }
          pos = group.nextPos;
        } else {
          if (hasChildren) lastCandidateStart = group.startPos;
          pos = group.nextPos;
        }
      }

      if (!descended) return '';
    }
    return '';
  }

  getSuggestions(
    typedLower: string,
    proximityCodesByPosition: number[][],
    limit = 12,
  ): LatinImeCandidate[] {
    if (!typedLower) return [];
    const results = new Map<string, number>();

    const addCandidate = (word: string, score: number) => {
      if (!word) return;
      const key = word.toLowerCase();
      const prev = results.get(key);
      if (prev === undefined || score > prev) {
        results.set(key, score);
      }
    };

    const maxNodesVisited = 2200;
    let visited = 0;

    // Recursive DFS with exact/proximity matching and prefix completion
    const walk = (
      nodePos: number,
      prefix: number[],
      typedIndex: number,
      exactPrefix: boolean,
      scoreBoost: number,
    ) => {
      if (nodePos < 0 || nodePos >= this.data.length || visited >= maxNodesVisited) return;
      if (prefix.length > typedLower.length + 5) return;
      visited += 1;

      const count = this.data[nodePos++];
      let cursor = nodePos;
      for (let i = 0; i < count; i += 1) {
        const group = readGroup(this.data, cursor);
        if (!group) return;
        cursor = group.nextPos;

        let nextTypedIndex = typedIndex;
        let nextExact = exactPrefix;
        let nextBoost = scoreBoost;
        let viable = true;

        for (let j = 0; j < group.chars.length; j += 1) {
          const code = group.chars[j];
          const lowerChar = String.fromCodePoint(code).toLowerCase();
          if (nextTypedIndex < typedLower.length) {
            const expectedChar = typedLower[nextTypedIndex];
            if (lowerChar === expectedChar) {
              nextTypedIndex += 1;
              nextBoost += 3;
            } else {
              const alts = proximityCodesByPosition[nextTypedIndex];
              const charCode = lowerChar.charCodeAt(0);
              const altIdx = alts ? alts.slice(0, 5).indexOf(charCode) : -1;
              if (altIdx > 0 && exactPrefix) {
                nextExact = false;
                nextTypedIndex += 1;
                nextBoost -= 25 * altIdx;
              } else {
                viable = false;
                break;
              }
            }
          }
        }

        if (!viable) continue;

        const nextPrefix = [...prefix, ...group.chars];

        if ((group.flags & FLAG_IS_TERMINAL) !== 0 && nextTypedIndex >= typedLower.length) {
          const word = codesToString(nextPrefix);
          const lengthDelta = Math.abs(word.length - typedLower.length);
          const exactMatchBonus = word.toLowerCase() === typedLower ? 240 : 0;
          const exactPrefixBonus = nextExact ? 90 : 0;
          const score = group.freq * 2 + exactMatchBonus + exactPrefixBonus + nextBoost - lengthDelta * 14;
          addCandidate(word, score);
        }

        if (group.childrenPos >= 0 && nextPrefix.length < typedLower.length + 4) {
          walk(group.childrenPos, nextPrefix, nextTypedIndex, nextExact, nextBoost);
        }
      }
    };

    walk(ROOT_OFFSET, [], 0, true, 0);

    return Array.from(results.entries())
      .map(([text, frequency]) => ({ text, frequency }))
      .sort((a, b) => b.frequency - a.frequency)
      .slice(0, limit);
  }

  getBigrams(previousWord: string, limit = 10): LatinImeCandidate[] {
    const group = this.getTerminalGroup(previousWord);
    if (!group || group.attributesPos < 0) return [];

    const results: LatinImeCandidate[] = [];
    let pos = group.attributesPos;
    let guard = 0;

    while (pos < this.data.length && guard < 64) {
      guard += 1;
      const flags = this.data[pos++];
      const freq = flags & MASK_ATTRIBUTE_FREQUENCY;
      const origin = pos;
      let offset = 0;

      switch (flags & MASK_ATTRIBUTE_ADDRESS_TYPE) {
        case FLAG_ATTRIBUTE_ADDRESS_TYPE_ONEBYTE:
          offset = this.data[pos];
          pos += 1;
          break;
        case FLAG_ATTRIBUTE_ADDRESS_TYPE_TWOBYTES:
          offset = (this.data[pos] << 8) + this.data[pos + 1];
          pos += 2;
          break;
        case FLAG_ATTRIBUTE_ADDRESS_TYPE_THREEBYTES:
          offset = (this.data[pos] << 16) + (this.data[pos + 1] << 8) + this.data[pos + 2];
          pos += 3;
          break;
        default:
          return results;
      }

      const targetAddr = (flags & FLAG_ATTRIBUTE_OFFSET_NEGATIVE) !== 0 ? origin - offset : origin + offset;
      const word = this.getWordAtAddress(targetAddr);
      if (word) {
        results.push({ text: word, frequency: freq });
      }
      if ((flags & FLAG_ATTRIBUTE_HAS_NEXT) === 0) break;
    }

    return results.sort((a, b) => b.frequency - a.frequency).slice(0, limit);
  }
}

class DictionaryManager {
  private readers: BinaryDictionaryReader[] = [];
  private loadingPromise: Promise<boolean> | null = null;
  private loaded = false;

  async ensureLoaded(): Promise<boolean> {
    if (this.loaded) return this.readers.length > 0;
    if (this.loadingPromise) return this.loadingPromise;

    this.loadingPromise = (async () => {
      const urls = ['/dictionaries/raw_en_binary.dict', '/dictionaries/raw-en_en_binary.dict'];
      const settled = await Promise.allSettled(
        urls.map(async (url) => {
          const response = await fetch(url);
          if (!response.ok) throw new Error(`HTTP ${response.status}`);
          const buffer = await response.arrayBuffer();
          return new BinaryDictionaryReader(buffer);
        }),
      );
      this.readers = settled
        .filter((item): item is PromiseFulfilledResult<BinaryDictionaryReader> => item.status === 'fulfilled')
        .map((item) => item.value);
      this.loaded = true;
      return this.readers.length > 0;
    })();

    return this.loadingPromise;
  }

  get loadedCount(): number {
    return this.readers.length;
  }

  getSuggestions(typed: string, proximityCodesByPosition: number[][]): string[] {
    const clean = typed.toLowerCase();
    if (!clean || this.readers.length === 0) return [];
    const merged = new Map<string, LatinImeCandidate>();
    for (const reader of this.readers) {
      for (const candidate of reader.getSuggestions(clean, proximityCodesByPosition, 12)) {
        const key = candidate.text.toLowerCase();
        const prev = merged.get(key);
        if (!prev || candidate.frequency > prev.frequency) {
          merged.set(key, candidate);
        }
      }
    }
    return Array.from(merged.values())
      .sort((a, b) => b.frequency - a.frequency)
      .slice(0, 5)
      .map((item) => item.text);
  }

  getBigrams(previousWord: string): string[] {
    if (!previousWord || this.readers.length === 0) return [];
    const merged = new Map<string, LatinImeCandidate>();
    for (const reader of this.readers) {
      for (const candidate of reader.getBigrams(previousWord, 10)) {
        const key = candidate.text.toLowerCase();
        const prev = merged.get(key);
        if (!prev || candidate.frequency > prev.frequency) {
          merged.set(key, candidate);
        }
      }
    }
    return Array.from(merged.values())
      .sort((a, b) => b.frequency - a.frequency)
      .slice(0, 5)
      .map((item) => item.text);
  }
}

export const dictionaryEngine = new DictionaryManager();
