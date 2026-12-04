import { getJson } from "@/lib/api-client";
import { EquipeDto } from "./types";

export const equipeApi = {
  listTeamsForTournament: (tournoiId: string) =>
    getJson<EquipeDto[]>(`/api/tournois/${tournoiId}/equipes`),
  findTeam: (tournoiId: string, equipeId: string) =>
    getJson<EquipeDto>(`/api/tournois/${tournoiId}/equipes/${equipeId}`),
};
