import { NextRequest, NextResponse } from "next/server";

const UPSTREAM_BASE =
  process.env.INTERNAL_API_URL ??
  process.env.NEXT_PUBLIC_API_URL ??
  "http://localhost:8080";

/**
 * Proxy strictement en lecture seule (GET uniquement) pour servir les SVG générés
 * par l'API Spring Boot interne depuis la même origine que web-client.
 */
export async function GET(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  const { path } = await context.params;
  const targetUrl = `${UPSTREAM_BASE}/api/avatars/${path.join("/")}${request.nextUrl.search}`;

  const upstreamResponse = await fetch(targetUrl, {
    method: "GET",
    headers: {
      Accept: "image/svg+xml, */*",
    },
    cache: "no-store",
  });

  const body = await upstreamResponse.arrayBuffer();
  const res = new NextResponse(body, {
    status: upstreamResponse.status,
  });

  const contentType = upstreamResponse.headers.get("content-type");
  if (contentType) {
    res.headers.set("content-type", contentType);
  }
  const cacheControl = upstreamResponse.headers.get("cache-control");
  if (cacheControl) {
    res.headers.set("cache-control", cacheControl);
  }

  return res;
}
