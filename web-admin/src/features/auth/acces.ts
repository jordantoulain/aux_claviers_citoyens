import { AuthUserDto, RoleUtilisateur } from "./types";

/** Écran d'enrôlement imposé tant que la double authentification n'est pas configurée. */
export const PAGE_ENROLEMENT_TOTP = "/double-authentification";

/** Pages ouvertes à un jury (les autres sont réservées aux administrateurs). */
const PAGES_JURY = ["/", "/equipes", "/profil"];

export interface EntreeNavigation {
  href: string;
  label: string;
  roles: RoleUtilisateur[];
}

export const NAVIGATION: EntreeNavigation[] = [
  { href: "/", label: "Tableau de bord", roles: ["ADMIN", "JURY"] },
  { href: "/tournois", label: "Tournois", roles: ["ADMIN"] },
  { href: "/equipes", label: "Équipes", roles: ["ADMIN", "JURY"] },
  { href: "/jeux", label: "Jeux & Barèmes", roles: ["ADMIN"] },
  { href: "/joueurs", label: "Joueurs", roles: ["ADMIN"] },
  { href: "/jurys", label: "Jurys", roles: ["ADMIN"] },
  { href: "/profil", label: "Profil", roles: ["ADMIN", "JURY"] },
];

export function estAdmin(user: AuthUserDto): boolean {
  return user.role === "ADMIN";
}

/** Le compte doit configurer sa double authentification avant d'accéder à quoi que ce soit. */
export function enrolementRequis(user: AuthUserDto): boolean {
  return user.totpObligatoire && !user.totpActive;
}

export function navigationPour(user: AuthUserDto): EntreeNavigation[] {
  if (enrolementRequis(user)) return [];
  return NAVIGATION.filter((item) => item.roles.includes(user.role));
}

export function pageAutorisee(user: AuthUserDto, pathname: string): boolean {
  if (enrolementRequis(user)) return pathname === PAGE_ENROLEMENT_TOTP;
  if (pathname === PAGE_ENROLEMENT_TOTP) return false;
  if (estAdmin(user)) return true;
  return PAGES_JURY.includes(pathname);
}

/** Page vers laquelle rediriger, ou `null` si la page courante est autorisée. */
export function redirectionPour(user: AuthUserDto, pathname: string): string | null {
  if (pageAutorisee(user, pathname)) return null;
  return enrolementRequis(user) ? PAGE_ENROLEMENT_TOTP : "/";
}
