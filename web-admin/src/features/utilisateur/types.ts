export interface UtilisateurDto {
  id: string;
  email: string;
  nom: string | null;
}

export interface UpdateUtilisateurInput {
  email?: string;
  nom?: string;
}

export interface UpdatePasswordInput {
  motDePasseActuel: string;
  nouveauMotDePasse: string;
}
