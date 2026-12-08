import { apiFetch } from "@/lib/api-client";
import {
  ClesApiCatalogueDto,
  JeuCatalogueDetailDto,
  JeuCatalogueResultatDto,
  SourceCatalogue,
  SourceCatalogueDto,
} from "./types";

export const catalogueApi = {
  sources: () => apiFetch<SourceCatalogueDto[]>("/api/catalogue-jeux/sources"),
  rechercher: (q: string, source?: SourceCatalogue) =>
    apiFetch<JeuCatalogueResultatDto[]>(
      `/api/catalogue-jeux/recherche?q=${encodeURIComponent(q)}${
        source ? `&source=${source}` : ""
      }`
    ),
  details: (idExterne: string, source?: SourceCatalogue) =>
    apiFetch<JeuCatalogueDetailDto>(
      `/api/catalogue-jeux/details/${encodeURIComponent(idExterne)}${
        source ? `?source=${source}` : ""
      }`
    ),
  cles: () => apiFetch<ClesApiCatalogueDto>("/api/catalogue-jeux/cles"),
  enregistrerCles: (source: SourceCatalogue, valeurs: Record<string, string>) =>
    apiFetch<ClesApiCatalogueDto>(`/api/catalogue-jeux/cles/${source}`, {
      method: "PUT",
      body: JSON.stringify({ valeurs }),
    }),
  supprimerCles: (source: SourceCatalogue) =>
    apiFetch<ClesApiCatalogueDto>(`/api/catalogue-jeux/cles/${source}`, {
      method: "DELETE",
    }),
};
