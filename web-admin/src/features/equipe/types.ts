import { JoueurDto } from "../joueur/types";

export interface EquipeDto {
  id: string;
  nom: string;
  urlImage: string | null;
  points: number;
  tournoiId: string;
  joueurs: JoueurDto[];
}
