import { EquipeDto } from "../equipe/types";
import { JeuSummaryDto } from "../jeu/types";
import { RoundSummaryDto } from "../round/types";

export interface TournoiSummaryDto {
  id: string;
  nom: string;
  statut: boolean;
  dateDebut: string | null;
  dateFin: string | null;
  nbEquipes: number;
  jeu: JeuSummaryDto;
}

export interface TournoiDetailDto {
  id: string;
  nom: string;
  statut: boolean;
  dateDebut: string | null;
  dateFin: string | null;
  nbEquipes: number;
  jeu: JeuSummaryDto;
  equipes: EquipeDto[];
  rounds: RoundSummaryDto[];
}

export interface CreateTournoiInput {
  nom: string;
  jeuId: string;
  nbEquipes: number;
  statut?: boolean;
  dateDebut?: string;
  dateFin?: string;
}

export interface UpdateTournoiInput {
  nom?: string;
  jeuId?: string;
  statut?: boolean;
  dateDebut?: string;
  dateFin?: string;
  nbEquipes?: number;
}

export type TournoiTemplateType =
  | "SINGLE_ELIMINATION"
  | "SINGLE_ELIMINATION_THIRD_PLACE"
  | "DOUBLE_ELIMINATION"
  | "ROUND_ROBIN"
  | "DOUBLE_ROUND_ROBIN"
  | "GROUP_STAGE"
  | "GROUP_STAGE_KNOCKOUT"
  | "SWISS_SYSTEM"
  | "GAUNTLET"
  | "FFA_LOBBIES";

export type SeedingStrategy = "ORDERED" | "BY_POINTS" | "RANDOM";

export interface TournoiTemplateInfoDto {
  type: TournoiTemplateType;
  label: string;
  description: string;
  category: string;
  minTeams: number;
  supportsNextRound: boolean;
  generatesAllRoundsAtOnce: boolean;
}

export interface GenerateTournamentTemplateInput {
  template: TournoiTemplateType;
  seeding?: SeedingStrategy;
  bestOf?: number;
  resetExistingRounds?: boolean;
  groupCount?: number;
  qualifiersPerGroup?: number;
  swissRounds?: number;
  teamsPerMatch?: number;
  ffaRounds?: number;
}

export interface GenerateNextRoundInput {
  template: TournoiTemplateType;
  bestOf?: number;
  groupCount?: number;
  qualifiersPerGroup?: number;
  swissRounds?: number;
  ffaQualifiers?: number;
}

export interface TournamentGenerationResultDto {
  tournoi: TournoiDetailDto;
  template: TournoiTemplateType;
  roundsCreated: number;
  matchesCreated: number;
  tournamentFinished: boolean;
  champion: EquipeDto | null;
  summaries: string[];
  message: string;
}
