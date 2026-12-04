import { getJson } from "@/lib/api-client";
import { RoundDetailDto, RoundSummaryDto } from "./types";

export const roundApi = {
  listRoundsForTournament: (tournoiId: string) =>
    getJson<RoundSummaryDto[]>(`/api/tournois/${tournoiId}/rounds`),
  getRoundInTournament: (tournoiId: string, roundId: string) =>
    getJson<RoundDetailDto>(`/api/tournois/${tournoiId}/rounds/${roundId}`),
};
