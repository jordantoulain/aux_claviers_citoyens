import { apiFetch } from "@/lib/api-client";
import { TournoiDetailDto } from "../tournoi/types";
import { RoundDetailDto, RoundSummaryDto } from "./types";

export const roundApi = {
  listRounds: (tournoiId: string) =>
    apiFetch<RoundSummaryDto[]>(`/api/tournois/${tournoiId}/rounds`),
  getRound: (tournoiId: string, roundId: string) =>
    apiFetch<RoundDetailDto>(`/api/tournois/${tournoiId}/rounds/${roundId}`),
  createRounds: (tournoiId: string, rounds: Array<{ numero: number }>) =>
    apiFetch<TournoiDetailDto>(`/api/tournois/${tournoiId}/rounds`, {
      method: "POST",
      body: JSON.stringify(rounds),
    }),
  deleteRound: (tournoiId: string, roundId: string) =>
    apiFetch<TournoiDetailDto>(
      `/api/tournois/${tournoiId}/rounds/${roundId}`,
      { method: "DELETE" }
    ),
};
