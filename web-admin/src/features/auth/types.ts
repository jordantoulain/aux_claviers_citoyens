import { SourceCatalogue } from "@/features/catalogue/types";

export interface AuthUserDto {
  id: string;
  email: string;
  nom: string | null;
  sourceCatalogue: SourceCatalogue;
}

export interface LoginInput {
  email: string;
  motDePasse: string;
}

export interface RegisterInput {
  email: string;
  motDePasse: string;
  nom?: string;
}
