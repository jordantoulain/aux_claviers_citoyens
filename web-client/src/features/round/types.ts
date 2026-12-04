import { MatchDto } from "../match/types";

export interface RoundSummaryDto {
  id: string;
  numero: number;
  matchIds: string[];
}

export interface RoundDetailDto {
  id: string;
  numero: number;
  tournoiId: string;
  matches: MatchDto[];
}
