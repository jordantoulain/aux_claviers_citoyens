import { getJson } from "@/lib/api-client";
import { JoueurDto } from "./types";

export const joueurApi = {
  listPlayers: () => getJson<JoueurDto[]>("/api/joueurs"),
  getPlayer: (joueurId: string) => getJson<JoueurDto>(`/api/joueurs/${joueurId}`),
};
