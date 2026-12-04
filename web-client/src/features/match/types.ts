export interface ParticipationDto {
  equipeId: string;
  equipeNom: string;
  score: number;
}

export interface MatchDto {
  id: string;
  numero: number;
  roundId: string;
  participations: ParticipationDto[];
}
