"use client";

import { ShieldAlert } from "lucide-react";
import { useAuth } from "@/features/auth/AuthContext";
import { DoubleAuthentificationCard } from "@/features/auth/DoubleAuthentificationCard";

/**
 * Enrôlement imposé à la première connexion : tant que la double authentification n'est pas
 * configurée, le compte n'a accès à aucune autre page (et l'API refuse toute autre opération).
 */
export default function EnrolementDoubleAuthentificationPage() {
  const { user } = useAuth();
  if (!user) return null;

  return (
    <div className="mx-auto max-w-3xl space-y-6 sm:space-y-8">
      <div className="glass-panel-strong p-5 sm:p-8">
        <p className="flex items-center gap-2 text-[11px] font-semibold tracking-[0.16em] uppercase text-[#E1000F]">
          <ShieldAlert className="h-4 w-4" aria-hidden />
          Étape obligatoire
        </p>
        <h1 className="mt-2 text-2xl font-semibold text-[#11141A]">
          Configurez la double authentification
        </h1>
        <p className="mt-2 text-sm text-[#5A6270]">
          Pour protéger le back-office, chaque compte doit être protégé par un
          code à usage unique en plus du mot de passe. Installez une application
          d&apos;authentification sur votre téléphone, confirmez votre mot de
          passe puis scannez le QR code. Vous accéderez ensuite à votre espace.
        </p>
        <p className="mt-2 break-all text-xs text-[#5A6270]">
          Compte : {user.email}
        </p>
      </div>

      <DoubleAuthentificationCard enrolement />
    </div>
  );
}
