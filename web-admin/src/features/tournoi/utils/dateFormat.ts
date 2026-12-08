/**
 * Convertit une date HTML `<input type="date">` (`YYYY-MM-DD`) vers le format attendu par l'API (`DD/MM/YYYY`).
 */
export function isoToFrDate(iso: string): string | undefined {
  const trimmed = iso.trim();
  if (!trimmed) return undefined;
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(trimmed);
  if (!match) return undefined;
  return `${match[3]}/${match[2]}/${match[1]}`;
}

/**
 * Convertit une date API (`DD/MM/YYYY`) vers le format HTML `<input type="date">` (`YYYY-MM-DD`).
 */
export function frToIsoDate(fr: string | null | undefined): string {
  if (!fr) return "";
  const trimmed = fr.trim();
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(trimmed);
  if (!match) return "";
  return `${match[3]}-${match[2]}-${match[1]}`;
}
