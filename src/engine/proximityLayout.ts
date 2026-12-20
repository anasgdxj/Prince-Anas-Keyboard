export const MAX_ALTERNATIVES = 16;

export interface LatinImeKeyPosition {
  charCode: number;
  centerX: number;
  centerY: number;
  width: number;
  height: number;
}

export interface LatinImeProximityLayout {
  maxProximityCharsSize: number;
  displayWidth: number;
  displayHeight: number;
  gridWidth: number;
  gridHeight: number;
  proximityChars: Int32Array;
  proximityCodesAt: (x: number, y: number, primaryCharCode: number) => number[];
}

export function buildLatinImeProximityLayout(
  displayWidth: number,
  displayHeight: number,
  keyPositions: LatinImeKeyPosition[],
): LatinImeProximityLayout | null {
  if (displayWidth <= 0 || displayHeight <= 0) return null;

  const seen = new Set<number>();
  const keys: LatinImeKeyPosition[] = [];
  for (const pos of keyPositions) {
    if (pos.charCode < 1 || pos.charCode > 127) continue;
    if (pos.width <= 0 || pos.height <= 0) continue;
    if (seen.has(pos.charCode)) continue;
    seen.add(pos.charCode);
    keys.push(pos);
    if (keys.length >= 64) break;
  }

  if (keys.length === 0) return null;

  const maxProximityCharsSize = MAX_ALTERNATIVES;
  const gridWidth = Math.max(1, Math.min(12, Math.floor(displayWidth)));
  const gridHeight = Math.max(1, Math.min(5, Math.floor(displayHeight)));
  const cellWidth = Math.floor((displayWidth + gridWidth - 1) / gridWidth);
  const cellHeight = Math.floor((displayHeight + gridHeight - 1) / gridHeight);
  const proximityChars = new Int32Array(gridWidth * gridHeight * maxProximityCharsSize);

  for (let gridY = 0; gridY < gridHeight; gridY += 1) {
    for (let gridX = 0; gridX < gridWidth; gridX += 1) {
      const sampleX = Math.min(displayWidth - 1, gridX * cellWidth + Math.floor(cellWidth / 2));
      const sampleY = Math.min(displayHeight - 1, gridY * cellHeight + Math.floor(cellHeight / 2));
      const nearest = [...keys].sort((a, b) => {
        const ax = (sampleX - a.centerX) / Math.max(1, a.width);
        const ay = (sampleY - a.centerY) / Math.max(1, a.height);
        const bx = (sampleX - b.centerX) / Math.max(1, b.width);
        const by = (sampleY - b.centerY) / Math.max(1, b.height);
        return ax * ax + ay * ay - (bx * bx + by * by);
      });
      const start = (gridY * gridWidth + gridX) * maxProximityCharsSize;
      nearest.slice(0, maxProximityCharsSize).forEach((key, index) => {
        proximityChars[start + index] = key.charCode;
      });
    }
  }

  return {
    maxProximityCharsSize,
    displayWidth,
    displayHeight,
    gridWidth,
    gridHeight,
    proximityChars,
    proximityCodesAt(x: number, y: number, primaryCharCode: number): number[] {
      const result: number[] = [primaryCharCode];
      const cw = Math.floor((displayWidth + gridWidth - 1) / gridWidth);
      const ch = Math.floor((displayHeight + gridHeight - 1) / gridHeight);
      if (cw <= 0 || ch <= 0) return result;
      const cellX = Math.min(gridWidth - 1, Math.max(0, Math.floor(x / cw)));
      const cellY = Math.min(gridHeight - 1, Math.max(0, Math.floor(y / ch)));
      const start = (cellY * gridWidth + cellX) * maxProximityCharsSize;
      for (let i = 0; i < maxProximityCharsSize; i += 1) {
        if (result.length >= MAX_ALTERNATIVES) break;
        const candidate = proximityChars[start + i];
        if (candidate <= 0 || result.includes(candidate)) continue;
        result.push(candidate);
      }
      return result;
    },
  };
}
