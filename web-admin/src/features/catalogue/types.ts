export type SourceCatalogue = "STEAM" | "FREETOGAME" | "RAWG" | "IGDB";

export interface SourceCatalogueDto {
  code: SourceCatalogue;
  libelle: string;
  disponible: boolean;
}

export interface JeuCatalogueResultatDto {
  idExterne: string;
  titre: string;
  urlVignette: string | null;
}

export interface JeuCatalogueDetailDto {
  source: SourceCatalogue;
  idExterne: string;
  titre: string;
  urlImage: string | null;
  urlBanniere: string | null;
}
