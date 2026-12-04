import { getJson } from "@/lib/api-client";
import { JeuDto } from "./types";

export const jeuApi = {
  listGames: () => getJson<JeuDto[]>("/api/jeux"),
  getGame: (jeuId: string) => getJson<JeuDto>(`/api/jeux/${jeuId}`),
};
