import { apiFetch } from "@/lib/api-client";
import { BaremeDto, EvenementDto, JeuDto } from "./types";

export const jeuApi = {
  listGames: () => apiFetch<JeuDto[]>("/api/jeux"),
  createGame: (body: { titre: string; urlImage: string; urlBanniere?: string }) =>
    apiFetch<JeuDto>("/api/jeux", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  updateGame: (jeuId: string, body: { titre?: string; urlImage?: string; urlBanniere?: string }) =>
    apiFetch<JeuDto>(`/api/jeux/${jeuId}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  deleteGame: (jeuId: string) =>
    apiFetch<{ message: string }>(`/api/jeux/${jeuId}`, {
      method: "DELETE",
    }),
  listEvenements: () => apiFetch<EvenementDto[]>("/api/evenements"),
  createEvenement: (body: { libelle: string }) =>
    apiFetch<EvenementDto>("/api/evenements", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  deleteEvenement: (evenementId: string) =>
    apiFetch<{ message: string }>(`/api/evenements/${evenementId}`, {
      method: "DELETE",
    }),
  upsertBareme: (jeuId: string, evenementId: string, points: number) =>
    apiFetch<BaremeDto>(`/api/jeux/${jeuId}/baremes/${evenementId}`, {
      method: "PUT",
      body: JSON.stringify({ points }),
    }),
  deleteBareme: (jeuId: string, evenementId: string) =>
    apiFetch<{ message: string }>(`/api/jeux/${jeuId}/baremes/${evenementId}`, {
      method: "DELETE",
    }),
};
