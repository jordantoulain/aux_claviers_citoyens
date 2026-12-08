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

export type OrigineCleApi = "ADMINISTRATION" | "ENVIRONNEMENT";

export interface CleApiChampDto {
  champ: string;
  libelle: string;
  configure: boolean;
  origine: OrigineCleApi | null;
  apercu: string | null;
}

export interface CleApiSourceDto {
  source: SourceCatalogue;
  libelle: string;
  disponible: boolean;
  champs: CleApiChampDto[];
}

export interface ClesApiCatalogueDto {
  saisiePossible: boolean;
  sources: CleApiSourceDto[];
}
