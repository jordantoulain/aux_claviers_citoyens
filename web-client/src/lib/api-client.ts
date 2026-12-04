const PUBLIC_API_URL =
  process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080";
const SERVER_API_URL =
  process.env.INTERNAL_API_URL ?? PUBLIC_API_URL;

/**
 * Client HTTP strictement en lecture seule (GET uniquement) pour la partie publique.
 */
export async function getJson<T>(path: string): Promise<T> {
  const baseUrl = typeof window === "undefined" ? SERVER_API_URL : PUBLIC_API_URL;
  const response = await fetch(`${baseUrl}${path}`, {
    method: "GET",
    cache: "no-store",
    headers: {
      Accept: "application/json",
    },
  });

  if (!response.ok) {
    throw new Error(`Erreur API (${response.status}) sur ${path}`);
  }

  return response.json() as Promise<T>;
}
