import { apiFetch } from "@/lib/api-client";
import { EquipeDto } from "./types";

export const equipeApi = {
  listTeams: (tournoiId: string) =>
    apiFetch<EquipeDto[]>(`/api/tournois/${tournoiId}/equipes`),
  createTeam: (
    tournoiId: string,
    body: { nom: string; urlImage?: string }
  ) =>
    apiFetch<EquipeDto>(`/api/tournois/${tournoiId}/equipes`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  updateTeam: (
    tournoiId: string,
    equipeId: string,
    body: { nom?: string; urlImage?: string; points?: number }
  ) =>
    apiFetch<EquipeDto>(`/api/tournois/${tournoiId}/equipes/${equipeId}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  removeTeam: (tournoiId: string, equipeId: string) =>
    apiFetch<{ message: string }>(
      `/api/tournois/${tournoiId}/equipes/${equipeId}`,
      { method: "DELETE" }
    ),
  addPlayer: (tournoiId: string, equipeId: string, joueurId: string) =>
    apiFetch<EquipeDto>(
      `/api/tournois/${tournoiId}/equipes/${equipeId}/joueurs/${joueurId}`,
      { method: "POST" }
    ),
  removePlayer: (tournoiId: string, equipeId: string, joueurId: string) =>
    apiFetch<EquipeDto>(
      `/api/tournois/${tournoiId}/equipes/${equipeId}/joueurs/${joueurId}`,
      { method: "DELETE" }
    ),
  awardEventPoints: (
    tournoiId: string,
    equipeId: string,
    evenementId: string
  ) =>
    apiFetch<EquipeDto>(
      `/api/tournois/${tournoiId}/equipes/${equipeId}/evenements/${evenementId}`,
      { method: "POST" }
    ),
};
