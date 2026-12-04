import { getJson } from "@/lib/api-client";
import { MatchDto } from "./types";

export const matchApi = {
  listMatchesForTournament: (tournoiId: string) =>
    getJson<MatchDto[]>(`/api/tournois/${tournoiId}/matches`),
  getMatchInTournament: (tournoiId: string, matchId: string) =>
    getJson<MatchDto>(`/api/tournois/${tournoiId}/matches/${matchId}`),
};
