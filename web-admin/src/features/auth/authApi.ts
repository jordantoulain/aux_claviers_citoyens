import { apiFetch } from "@/lib/api-client";
import { AuthUserDto, LoginInput, RegisterInput, TotpChallengeDto } from "./types";

export const authApi = {
  /** Étape 1 : renvoie le profil, ou une demande de code TOTP (HTTP 202). */
  login: (body: LoginInput) =>
    apiFetch<AuthUserDto | TotpChallengeDto>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  /** Étape 2 : code TOTP à 6 chiffres ou code de secours. */
  loginTotp: (code: string) =>
    apiFetch<AuthUserDto>("/api/auth/login/totp", {
      method: "POST",
      body: JSON.stringify({ code }),
    }),
  register: (body: RegisterInput) =>
    apiFetch<AuthUserDto>("/api/auth/register", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  me: () => apiFetch<AuthUserDto>("/api/auth/me"),
  logout: () =>
    apiFetch<{ message: string }>("/api/auth/logout", {
      method: "POST",
    }),
};
