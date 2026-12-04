import { apiFetch } from "@/lib/api-client";
import { EquipeDto } from "../equipe/types";
import {
  CreateTournoiInput,
  TournoiDetailDto,
  TournoiSummaryDto,
  UpdateTournoiInput,
} from "./types";

export const tournoiApi = {
  listTournaments: () => apiFetch<TournoiSummaryDto[]>("/api/tournois"),
  getTournament: (tournoiId: string) =>
    apiFetch<TournoiDetailDto>(`/api/tournois/${tournoiId}`),
  createTournament: (body: CreateTournoiInput) =>
    apiFetch<TournoiDetailDto>("/api/tournois", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  updateTournament: (tournoiId: string, body: UpdateTournoiInput) =>
    apiFetch<TournoiDetailDto>(`/api/tournois/${tournoiId}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  deleteTournament: (tournoiId: string) =>
    apiFetch<{ message: string }>(`/api/tournois/${tournoiId}`, {
      method: "DELETE",
    }),
  getClassement: (tournoiId: string) =>
    apiFetch<EquipeDto[]>(`/api/tournois/${tournoiId}/classement`),
};
