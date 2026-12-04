import { NextRequest, NextResponse } from "next/server";

const UPSTREAM_BASE =
  process.env.INTERNAL_API_URL ??
  process.env.NEXT_PUBLIC_API_URL ??
  "http://localhost:8080";

async function proxyRequest(
  request: NextRequest,
  context: { params: Promise<{ path: string[] }> }
) {
  const { path } = await context.params;
  const targetUrl = `${UPSTREAM_BASE}/api/${path.join("/")}${request.nextUrl.search}`;

  const headers = new Headers();
  const cookie = request.headers.get("cookie");
  if (cookie) headers.set("cookie", cookie);

  const contentType = request.headers.get("content-type");
  if (contentType) headers.set("content-type", contentType);

  const accept = request.headers.get("accept");
  if (accept) headers.set("accept", accept);

  const hasBody = !["GET", "HEAD"].includes(request.method);
  const body = hasBody ? await request.arrayBuffer() : undefined;

  const upstreamResponse = await fetch(targetUrl, {
    method: request.method,
    headers,
    body,
    cache: "no-store",
  });

  const responseBody = await upstreamResponse.arrayBuffer();
  const res = new NextResponse(responseBody, {
    status: upstreamResponse.status,
  });

  const resContentType = upstreamResponse.headers.get("content-type");
  if (resContentType) res.headers.set("content-type", resContentType);

  const setCookies = upstreamResponse.headers.getSetCookie?.() ?? [];
  for (const sc of setCookies) {
    res.headers.append("set-cookie", sc);
  }

  return res;
}

export const GET = proxyRequest;
export const POST = proxyRequest;
export const PUT = proxyRequest;
export const PATCH = proxyRequest;
export const DELETE = proxyRequest;
export const OPTIONS = proxyRequest;
