import { SourceCatalogue } from "@/features/catalogue/types";

export interface AuthUserDto {
  id: string;
  email: string;
  nom: string | null;
  sourceCatalogue: SourceCatalogue;
  totpActive: boolean;
}

/** Réponse 202 de /api/auth/login : un code TOTP est requis. */
export interface TotpChallengeDto {
  totpRequis: true;
  message: string;
}

export interface TotpInitialisationDto {
  secret: string;
  otpauthUri: string;
  qrCode: string;
}

export interface TotpCodesSecoursDto {
  codesSecours: string[];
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
