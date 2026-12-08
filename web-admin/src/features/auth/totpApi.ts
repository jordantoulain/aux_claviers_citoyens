import { apiFetch } from "@/lib/api-client";
import { TotpCodesSecoursDto, TotpInitialisationDto } from "./types";

export const totpApi = {
  initialiser: (motDePasse: string) =>
    apiFetch<TotpInitialisationDto>("/api/auth/totp/initialisation", {
      method: "POST",
      body: JSON.stringify({ motDePasse }),
    }),
  activer: (code: string) =>
    apiFetch<TotpCodesSecoursDto>("/api/auth/totp/activation", {
      method: "POST",
      body: JSON.stringify({ code }),
    }),
  desactiver: (motDePasse: string, code: string) =>
    apiFetch<{ message: string }>("/api/auth/totp/desactivation", {
      method: "POST",
      body: JSON.stringify({ motDePasse, code }),
    }),
  regenererCodesSecours: (code: string) =>
    apiFetch<TotpCodesSecoursDto>("/api/auth/totp/codes-secours", {
      method: "POST",
      body: JSON.stringify({ code }),
    }),
};
