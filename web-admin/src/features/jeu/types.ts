export interface BaremeDto {
  evenementId: string;
  libelle: string;
  points: number;
}

export interface EvenementDto {
  id: string;
  libelle: string;
}

export interface JeuSummaryDto {
  id: string;
  titre: string;
  urlImage: string | null;
  urlBanniere: string | null;
}

export interface JeuDto {
  id: string;
  titre: string;
  urlImage: string | null;
  urlBanniere: string | null;
  baremes: BaremeDto[];
}
