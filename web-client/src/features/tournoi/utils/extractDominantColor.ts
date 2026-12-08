export interface AdaptiveThemePalette {
  accent: string;
  accentInk: string;
  accentSoft: string;
  secondary: string;
  orb1: string;
  orb2: string;
  source: "image" | "fallback";
}

export const DEFAULT_TOURNAMENT_PALETTE: AdaptiveThemePalette = {
  accent: "#000091",
  accentInk: "#FFFFFF",
  accentSoft: "rgba(0, 0, 145, 0.10)",
  secondary: "#E1000F",
  orb1: "#0038B8",
  orb2: "#E1000F",
  source: "fallback",
};

const PALETTE_CACHE = new Map<string, AdaptiveThemePalette>();

function rgbToHex(r: number, g: number, b: number): string {
  const clamp = (v: number) =>
    Math.max(0, Math.min(255, Math.round(v)))
      .toString(16)
      .padStart(2, "0");
  return `#${clamp(r)}${clamp(g)}${clamp(b)}`;
}

function rgbToHsl(r: number, g: number, b: number): [number, number, number] {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const l = (max + min) / 2;

  if (max === min) {
    return [0, 0, l];
  }

  const d = max - min;
  const s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
  let h = 0;
  switch (max) {
    case rn:
      h = (gn - bn) / d + (gn < bn ? 6 : 0);
      break;
    case gn:
      h = (bn - rn) / d + 2;
      break;
    case bn:
      h = (rn - gn) / d + 4;
      break;
  }
  return [h * 60, s, l];
}

function hslToRgb(h: number, s: number, l: number): [number, number, number] {
  const c = (1 - Math.abs(2 * l - 1)) * s;
  const x = c * (1 - Math.abs(((h / 60) % 2) - 1));
  const m = l - c / 2;

  let r = 0;
  let g = 0;
  let b = 0;
  if (h < 60) [r, g, b] = [c, x, 0];
  else if (h < 120) [r, g, b] = [x, c, 0];
  else if (h < 180) [r, g, b] = [0, c, x];
  else if (h < 240) [r, g, b] = [0, x, c];
  else if (h < 300) [r, g, b] = [x, 0, c];
  else [r, g, b] = [c, 0, x];

  return [(r + m) * 255, (g + m) * 255, (b + m) * 255];
}

function relativeLuminance(r: number, g: number, b: number): number {
  const linear = [r, g, b].map((c) => {
    const v = c / 255;
    return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
  });
  return 0.2126 * linear[0] + 0.7152 * linear[1] + 0.0722 * linear[2];
}

function hueDistance(h1: number, h2: number): number {
  const diff = Math.abs(h1 - h2);
  return Math.min(diff, 360 - diff);
}

/**
 * Palette de repli déterministe basée sur le titre du jeu si l'image est absente ou hors-ligne.
 */
export function buildFallbackPaletteForTitle(
  title: string
): AdaptiveThemePalette {
  const lower = title.toLowerCase();
  if (lower.includes("rocket")) {
    return {
      accent: "#0369A1",
      accentInk: "#FFFFFF",
      accentSoft: "rgba(3, 105, 161, 0.12)",
      secondary: "#EA580C",
      orb1: "#0284C7",
      orb2: "#F97316",
      source: "fallback",
    };
  }
  if (lower.includes("fortnite")) {
    return {
      accent: "#6D28D9",
      accentInk: "#FFFFFF",
      accentSoft: "rgba(109, 40, 217, 0.12)",
      secondary: "#0EA5E9",
      orb1: "#7C3AED",
      orb2: "#38BDF8",
      source: "fallback",
    };
  }
  if (lower.includes("league") || lower.includes("lol")) {
    return {
      accent: "#0F4C81",
      accentInk: "#FFFFFF",
      accentSoft: "rgba(15, 76, 129, 0.12)",
      secondary: "#B45309",
      orb1: "#1D4ED8",
      orb2: "#D97706",
      source: "fallback",
    };
  }

  let hash = 0;
  for (let i = 0; i < title.length; i++) {
    hash = (hash * 31 + title.charCodeAt(i)) >>> 0;
  }
  const hue = hash % 360;
  const [r, g, b] = hslToRgb(hue, 0.68, 0.36);
  const [r2, g2, b2] = hslToRgb((hue + 48) % 360, 0.72, 0.52);
  return {
    accent: rgbToHex(r, g, b),
    accentInk: "#FFFFFF",
    accentSoft: `rgba(${Math.round(r)}, ${Math.round(g)}, ${Math.round(b)}, 0.12)`,
    secondary: rgbToHex(r2, g2, b2),
    orb1: rgbToHex(r, g, b),
    orb2: rgbToHex(r2, g2, b2),
    source: "fallback",
  };
}

function buildPaletteFromPixels(
  data: Uint8ClampedArray,
  fallbackTitle: string
): AdaptiveThemePalette {
  const buckets = new Map<
    number,
    { weight: number; rSum: number; gSum: number; bSum: number; hue: number; sat: number; lum: number }
  >();

  for (let i = 0; i < data.length; i += 4) {
    const a = data[i + 3];
    if (a < 128) continue;

    const r = data[i];
    const g = data[i + 1];
    const b = data[i + 2];
    const [h, s, l] = rgbToHsl(r, g, b);

    // Ignore le quasi-noir, le quasi-blanc et le gris terne
    if (l < 0.1 || l > 0.92 || s < 0.16) continue;

    // 24 tranches de teinte (15°) + 2 tranches de luminosité pour garder la vraie couleur dominante
    const hueBin = Math.floor(h / 15) % 24;
    const lumBin = l < 0.48 ? 0 : 1;
    const key = hueBin * 2 + lumBin;

    // Poids favorisant les couleurs vives et lisibles
    const weight = (0.4 + s * 1.8) * (1 - Math.abs(l - 0.45));
    const current = buckets.get(key) ?? {
      weight: 0,
      rSum: 0,
      gSum: 0,
      bSum: 0,
      hue: h,
      sat: s,
      lum: l,
    };
    current.weight += weight;
    current.rSum += r * weight;
    current.gSum += g * weight;
    current.bSum += b * weight;
    buckets.set(key, current);
  }

  if (buckets.size === 0) {
    return buildFallbackPaletteForTitle(fallbackTitle);
  }

  const ranked = Array.from(buckets.values()).sort((a, b) => b.weight - a.weight);
  const top = ranked[0];
  const rawR = top.rSum / top.weight;
  const rawG = top.gSum / top.weight;
  const rawB = top.bSum / top.weight;
  const [domH, domS, domL] = rgbToHsl(rawR, rawG, rawB);

  // Ajuste légèrement la luminosité pour garantir une couleur d'accent nette et lisible
  const uiL = Math.min(0.48, Math.max(0.24, domL));
  const uiS = Math.min(0.88, Math.max(0.45, domS));
  const [accR, accG, accB] = hslToRgb(domH, uiS, uiL);

  // Couleur secondaire : prochaine teinte distincte (>= 35°), sinon teinte décalée
  const secondaryBucket = ranked.find((b) => {
    const bR = b.rSum / b.weight;
    const bG = b.gSum / b.weight;
    const bB = b.bSum / b.weight;
    const [bh] = rgbToHsl(bR, bG, bB);
    return hueDistance(domH, bh) >= 35;
  });

  let secR: number;
  let secG: number;
  let secB: number;
  if (secondaryBucket) {
    secR = secondaryBucket.rSum / secondaryBucket.weight;
    secG = secondaryBucket.gSum / secondaryBucket.weight;
    secB = secondaryBucket.bSum / secondaryBucket.weight;
  } else {
    [secR, secG, secB] = hslToRgb((domH + 45) % 360, uiS, 0.52);
  }

  const lum = relativeLuminance(accR, accG, accB);
  const accentInk = lum > 0.42 ? "#11141A" : "#FFFFFF";

  return {
    accent: rgbToHex(accR, accG, accB),
    accentInk,
    accentSoft: `rgba(${Math.round(accR)}, ${Math.round(accG)}, ${Math.round(accB)}, 0.12)`,
    secondary: rgbToHex(secR, secG, secB),
    orb1: rgbToHex(rawR, rawG, rawB),
    orb2: rgbToHex(secR, secG, secB),
    source: "image",
  };
}

/**
 * Extrait la palette dominante d'une image de couverture de jeu côté navigateur,
 * avec mise en cache mémoire et repli déterministe en cas d'image inaccessible.
 */
export async function extractDominantPalette(
  imageUrl: string | null | undefined,
  gameTitle: string
): Promise<AdaptiveThemePalette> {
  if (!imageUrl) {
    return buildFallbackPaletteForTitle(gameTitle);
  }

  const cacheKey = `${gameTitle}::${imageUrl}`;
  const cached = PALETTE_CACHE.get(cacheKey);
  if (cached) return cached;

  const targetSrc = imageUrl.startsWith("/")
    ? imageUrl
    : `/api/media-proxy?url=${encodeURIComponent(imageUrl)}`;

  try {
    const img = await new Promise<HTMLImageElement>((resolve, reject) => {
      const el = new Image();
      el.crossOrigin = "anonymous";
      el.onload = () => resolve(el);
      el.onerror = () => reject(new Error("Image load failed"));
      el.src = targetSrc;
    });

    const size = 32;
    const canvas = document.createElement("canvas");
    canvas.width = size;
    canvas.height = size;
    const ctx = canvas.getContext("2d", { willReadFrequently: true });
    if (!ctx) {
      return buildFallbackPaletteForTitle(gameTitle);
    }

    ctx.drawImage(img, 0, 0, size, size);
    const pixels = ctx.getImageData(0, 0, size, size).data;
    const palette = buildPaletteFromPixels(pixels, gameTitle);
    PALETTE_CACHE.set(cacheKey, palette);
    return palette;
  } catch {
    const fallback = buildFallbackPaletteForTitle(gameTitle);
    PALETTE_CACHE.set(cacheKey, fallback);
    return fallback;
  }
}
