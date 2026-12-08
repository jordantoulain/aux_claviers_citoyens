import { Check, X } from "lucide-react";
import { passwordRules } from "./passwordPolicy";

/** Liste des règles de mot de passe, cochées au fil de la saisie. */
export function PasswordRules({ password }: { password: string }) {
  return (
    <ul className="grid grid-cols-1 gap-1 text-[11px] sm:grid-cols-2">
      {passwordRules(password).map((rule) => (
        <li
          key={rule.label}
          className={`flex items-center gap-1.5 ${
            rule.ok ? "text-[#18753C]" : "text-[#5A6270]"
          }`}
        >
          {rule.ok ? (
            <Check className="h-3.5 w-3.5" aria-hidden />
          ) : (
            <X className="h-3.5 w-3.5" aria-hidden />
          )}
          <span>{rule.label}</span>
        </li>
      ))}
      <li className="text-[#5A6270] sm:col-span-2">
        Ni votre e-mail, ni votre nom, ni un mot de passe courant. Une phrase
        de passe longue est recommandée.
      </li>
    </ul>
  );
}
