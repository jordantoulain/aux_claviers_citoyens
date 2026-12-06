import { NextRequest, NextResponse } from "next/server";

const MAX_BYTES = 5 * 1024 * 1024; // 5 Mo max

function isBlockedHostname(hostname: string): boolean {
  const host = hostname.toLowerCase();
  if (
    host === "localhost" ||
    host === "127.0.0.1" ||
    host === "::1" ||
    host === "0.0.0.0" ||
    host.endsWith(".local") ||
    host.endsWith(".internal")
  ) {
    return true;
  }

  // Bloque les IP privées IPv4 courantes (anti-SSRF)
  if (/^10\./.test(host)) return true;
  if (/^192\.168\./.test(host)) return true;
  if (/^169\.254\./.test(host)) return true;
  const m172 = /^172\.(\d+)\./.exec(host);
  if (m172) {
    const second = Number(m172[1]);
    if (second >= 16 && second <= 31) return true;
  }
  return false;
}

/**
 * Proxy strictement en lecture seule (GET uniquement) permettant au navigateur
 * d'analyser les pixels d'une jaquette HTTPS externe sur un canvas sans erreur CORS.
 */
export async function GET(request: NextRequest) {
  const rawUrl = request.nextUrl.searchParams.get("url");
  if (!rawUrl) {
    return NextResponse.json(
      { error: "Paramètre url requis." },
      { status: 400 }
    );
  }

  let parsed: URL;
  try {
    parsed = new URL(rawUrl);
  } catch {
    return NextResponse.json({ error: "URL invalide." }, { status: 400 });
  }

  if (parsed.protocol !== "https:" || isBlockedHostname(parsed.hostname)) {
    return NextResponse.json(
      { error: "Seules les URL HTTPS publiques sont autorisées." },
      { status: 400 }
    );
  }

  try {
    const upstream = await fetch(parsed.toString(), {
      method: "GET",
      signal: AbortSignal.timeout(4000),
      headers: {
        Accept: "image/*",
      },
      cache: "force-cache",
    });

    if (!upstream.ok) {
      return NextResponse.json(
        { error: `Image distante indisponible (${upstream.status}).` },
        { status: 502 }
      );
    }

    const contentType = upstream.headers.get("content-type") ?? "";
    if (!contentType.toLowerCase().startsWith("image/")) {
      return NextResponse.json(
        { error: "La ressource distante n'est pas une image." },
        { status: 415 }
      );
    }

    const contentLength = Number(upstream.headers.get("content-length") ?? "0");
    if (contentLength > MAX_BYTES) {
      return NextResponse.json(
        { error: "Image trop volumineuse." },
        { status: 413 }
      );
    }

    const buffer = await upstream.arrayBuffer();
    if (buffer.byteLength > MAX_BYTES) {
      return NextResponse.json(
        { error: "Image trop volumineuse." },
        { status: 413 }
      );
    }

    return new NextResponse(buffer, {
      status: 200,
      headers: {
        "content-type": contentType,
        "cache-control": "public, max-age=86400",
        "x-content-type-options": "nosniff",
      },
    });
  } catch {
    return NextResponse.json(
      { error: "Impossible de récupérer l'image distante." },
      { status: 502 }
    );
  }
}
