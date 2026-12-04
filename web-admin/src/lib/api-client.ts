export class ApiError extends Error {
  status: number;

  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

export async function apiFetch<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const response = await fetch(path, {
    ...options,
    credentials: "include",
    cache: "no-store",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
      ...(options.headers ?? {}),
    },
  });

  if (!response.ok) {
    let message = `Erreur HTTP ${response.status}`;
    try {
      const data = (await response.json()) as {
        message?: string;
        details?: Array<{ field: string; message: string }>;
      };
      if (data.details && data.details.length > 0) {
        message = data.details.map((d) => `${d.field}: ${d.message}`).join(" | ");
      } else if (data.message) {
        message = data.message;
      }
    } catch {
      // ignore json parse error
    }
    throw new ApiError(response.status, message);
  }

  return response.json() as Promise<T>;
}
