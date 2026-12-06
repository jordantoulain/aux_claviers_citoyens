import { apiFetch } from "@/lib/api-client";
import { RoundDetailDto } from "../round/types";
import { MatchDto } from "./types";

export const matchApi = {
  listMatchesForTournament: (tournoiId: string) =>
    apiFetch<MatchDto[]>(`/api/tournois/${tournoiId}/matches`),
  createMatchInRound: (
    roundId: string,
    body: { numero: number; equipeIds: string[] }
  ) =>
    apiFetch<RoundDetailDto>(`/api/rounds/${roundId}/matches`, {
      method: "POST",
      body: JSON.stringify(body),
    }),
  createMatchesInRound: (
    roundId: string,
    matches: Array<{ numero: number; equipeIds: string[] }>
  ) =>
    apiFetch<RoundDetailDto>(`/api/rounds/${roundId}/matches/batch`, {
      method: "POST",
      body: JSON.stringify(matches),
    }),
  deleteMatchInRound: (roundId: string, matchId: string) =>
    apiFetch<RoundDetailDto>(`/api/rounds/${roundId}/matches/${matchId}`, {
      method: "DELETE",
    }),
  updateMatchScore: (
    tournoiId: string,
    matchId: string,
    equipeId: string,
    score: number
  ) =>
    apiFetch<{ message: string }>(
      `/api/tournois/${tournoiId}/matches/${matchId}/score`,
      {
        method: "PATCH",
        body: JSON.stringify({ equipeId, score }),
      }
    ),
};
