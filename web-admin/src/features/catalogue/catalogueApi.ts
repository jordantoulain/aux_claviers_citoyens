import { apiFetch } from "@/lib/api-client";
import {
  JeuCatalogueDetailDto,
  JeuCatalogueResultatDto,
  SourceCatalogueDto,
} from "./types";

export const catalogueApi = {
  sources: () => apiFetch<SourceCatalogueDto[]>("/api/catalogue-jeux/sources"),
  rechercher: (q: string) =>
    apiFetch<JeuCatalogueResultatDto[]>(
      `/api/catalogue-jeux/recherche?q=${encodeURIComponent(q)}`
    ),
  details: (idExterne: string) =>
    apiFetch<JeuCatalogueDetailDto>(
      `/api/catalogue-jeux/details/${encodeURIComponent(idExterne)}`
    ),
};
