import { SourceCatalogue } from "@/features/catalogue/types";

export interface UtilisateurDto {
  id: string;
  email: string;
  nom: string | null;
  sourceCatalogue: SourceCatalogue;
}

export interface UpdateUtilisateurInput {
  email?: string;
  nom?: string;
  sourceCatalogue?: SourceCatalogue;
}

export interface UpdatePasswordInput {
  motDePasseActuel: string;
  nouveauMotDePasse: string;
}
