import { apiFetch } from "@/lib/api-client";
import { CreateJuryInput, JuryDto } from "./types";

export const juryApi = {
  lister: () => apiFetch<JuryDto[]>("/api/jurys"),
  creer: (body: CreateJuryInput) =>
    apiFetch<JuryDto>("/api/jurys", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  supprimer: (juryId: string) =>
    apiFetch<{ message: string }>(`/api/jurys/${juryId}`, { method: "DELETE" }),
  attribuerTournoi: (juryId: string, tournoiId: string) =>
    apiFetch<JuryDto>(`/api/jurys/${juryId}/tournois/${tournoiId}`, {
      method: "POST",
    }),
  retirerTournoi: (juryId: string, tournoiId: string) =>
    apiFetch<JuryDto>(`/api/jurys/${juryId}/tournois/${tournoiId}`, {
      method: "DELETE",
    }),
};
