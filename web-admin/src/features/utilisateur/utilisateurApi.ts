import { apiFetch } from "@/lib/api-client";
import {
  UpdatePasswordInput,
  UpdateUtilisateurInput,
  UtilisateurDto,
} from "./types";

export const utilisateurApi = {
  getById: (userId: string) =>
    apiFetch<UtilisateurDto>(`/api/utilisateurs/${userId}`),
  updateDetails: (userId: string, body: UpdateUtilisateurInput) =>
    apiFetch<UtilisateurDto>(`/api/utilisateurs/${userId}`, {
      method: "PUT",
      body: JSON.stringify(body),
    }),
  updatePassword: (userId: string, body: UpdatePasswordInput) =>
    apiFetch<{ message: string }>(`/api/utilisateurs/${userId}/password`, {
      method: "PATCH",
      body: JSON.stringify(body),
    }),
};
