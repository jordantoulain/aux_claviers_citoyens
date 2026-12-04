import { getJson } from "@/lib/api-client";
import { EquipeDto } from "../equipe/types";
import { TournoiDetailDto, TournoiSummaryDto } from "./types";

export const tournoiApi = {
  listTournaments: (params?: {
    jeuId?: string;
    statut?: boolean;
    search?: string;
  }) => {
    const query = new URLSearchParams();
    if (params?.jeuId) query.set("jeuId", params.jeuId);
    if (typeof params?.statut === "boolean")
      query.set("statut", String(params.statut));
    if (params?.search) query.set("search", params.search);
    const qs = query.toString();
    return getJson<TournoiSummaryDto[]>(`/api/tournois${qs ? `?${qs}` : ""}`);
  },
  getTournament: (tournoiId: string) =>
    getJson<TournoiDetailDto>(`/api/tournois/${tournoiId}`),
  getClassement: (tournoiId: string) =>
    getJson<EquipeDto[]>(`/api/tournois/${tournoiId}/classement`),
};
