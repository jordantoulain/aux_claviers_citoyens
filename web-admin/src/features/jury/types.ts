export interface TournoiAttribueDto {
  id: string;
  nom: string;
}

export interface JuryDto {
  id: string;
  email: string;
  nom: string | null;
  /** Le jury a configuré sa double authentification (première connexion effectuée). */
  totpActive: boolean;
  tournois: TournoiAttribueDto[];
}

export interface CreateJuryInput {
  email: string;
  motDePasse: string;
  nom?: string;
  tournoiIds: string[];
}
