import { apiFetch } from "@/lib/api-client";
import { AuthUserDto, LoginInput, RegisterInput } from "./types";

export const authApi = {
  login: (body: LoginInput) =>
    apiFetch<AuthUserDto>("/api/auth/login", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  register: (body: RegisterInput) =>
    apiFetch<AuthUserDto>("/api/auth/register", {
      method: "POST",
      body: JSON.stringify(body),
    }),
  me: () => apiFetch<AuthUserDto>("/api/auth/me"),
  logout: () =>
    apiFetch<{ message: string }>("/api/auth/logout", {
      method: "POST",
    }),
};
