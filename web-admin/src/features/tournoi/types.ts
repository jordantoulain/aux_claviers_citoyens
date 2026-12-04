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
