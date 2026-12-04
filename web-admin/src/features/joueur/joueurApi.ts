import { apiFetch } from "@/lib/api-client";
import { JoueurDto } from "./types";

export const joueurApi = {
  listPlayers: () => apiFetch<JoueurDto[]>("/api/joueurs"),
  createPlayer: (body: { tagname: string; urlAvatar?: string }) =>
    apiFetch<JoueurDto>("/api/joueurs", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  updatePlayer: (
    joueurId: string,
    body: { tagname?: string; urlAvatar?: string }
  ) =>
    apiFetch<JoueurDto>(`/api/joueurs/${joueurId}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  deletePlayer: (joueurId: string) =>
    apiFetch<{ message: string }>(`/api/joueurs/${joueurId}`, {
      method: "DELETE",
    }),
};
