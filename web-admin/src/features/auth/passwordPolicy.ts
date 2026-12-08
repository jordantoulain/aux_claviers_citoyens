/**
 * Politique de mot de passe (recommandations ANSSI / CNIL), identique à celle de l'API.
 * La vérification côté client sert uniquement à guider la saisie : l'API fait foi.
 */
export const PASSWORD_MIN_LENGTH = 12;
export const PASSWORD_MAX_LENGTH = 128;

export interface PasswordRule {
  label: string;
  ok: boolean;
}

export function passwordRules(password: string): PasswordRule[] {
  const length = Array.from(password).length;
  return [
    {
      label: `${PASSWORD_MIN_LENGTH} caractères minimum`,
      ok: length >= PASSWORD_MIN_LENGTH && length <= PASSWORD_MAX_LENGTH,
    },
    { label: "Une majuscule", ok: /\p{Lu}/u.test(password) },
    { label: "Une minuscule", ok: /\p{Ll}/u.test(password) },
    { label: "Un chiffre", ok: /\p{Nd}/u.test(password) },
    { label: "Un caractère spécial", ok: /[^\p{L}\p{Nd}]/u.test(password) },
    {
      label: "Pas plus de 3 caractères identiques à la suite",
      ok: password.length === 0 || !/(.)\1{3}/u.test(password),
    },
  ];
}

export function isPasswordCompliant(password: string): boolean {
  return passwordRules(password).every((r) => r.ok);
}
