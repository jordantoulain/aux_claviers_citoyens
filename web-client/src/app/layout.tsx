import type { Metadata } from "next";
import "./globals.css";
import { TricolorShell } from "@/components/TricolorShell";

export const metadata: Metadata = {
  title: "Aux Claviers Citoyens — Suivi des tournois",
  description:
    "Plateforme publique de consultation en temps réel des tournois e-sport, classements et brackets (CND).",
  manifest: "/site.webmanifest",
  icons: {
    icon: [
      { url: "/favicon.ico" },
      { url: "/favicon.svg", type: "image/svg+xml" },
      { url: "/favicon-96x96.png", sizes: "96x96", type: "image/png" },
    ],
    apple: [{ url: "/apple-touch-icon.png", sizes: "180x180" }],
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="fr">
      <body className="font-sans antialiased">
        <TricolorShell>{children}</TricolorShell>
      </body>
    </html>
  );
}
