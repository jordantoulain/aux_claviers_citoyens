"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowLeft,
  ArrowRight,
  Calendar,
  Check,
  Gamepad2,
  Plus,
  Sparkles,
  Users,
  X,
} from "lucide-react";
import { CustomCheckbox } from "@/components/CustomCheckbox";
import { CustomDatePicker } from "@/components/CustomDatePicker";
import { CustomSelect } from "@/components/CustomSelect";
import { equipeApi } from "@/features/equipe/equipeApi";
import { JeuDto } from "@/features/jeu/types";
import { tournoiApi } from "../tournoiApi";
import {
  SeedingStrategy,
  TournoiTemplateInfoDto,
  TournoiTemplateType,
} from "../types";
import { isoToFrDate } from "../utils/dateFormat";
import { generateTournamentRounds } from "../utils/tournamentGenerator";

interface TournamentCreationWizardProps {
  jeux: JeuDto[];
  templates: TournoiTemplateInfoDto[];
  onCreated: (message: string) => Promise<void>;
  onClose?: () => void;
}

const TEAM_PRESETS = [2, 4, 6, 8, 16, 32];

const STEPS = [
  { id: 1, title: "Identité & Jeu", icon: Gamepad2 },
  { id: 2, title: "Capacité & Format", icon: Calendar },
  { id: 3, title: "Équipes & Lancement", icon: Users },
] as const;

export function TournamentCreationWizard({
  jeux,
  templates,
  onCreated,
  onClose,
}: TournamentCreationWizardProps) {
  const router = useRouter();
  const [step, setStep] = useState<1 | 2 | 3>(1);

  // Étape 1
  const [nom, setNom] = useState("");
  const [jeuId, setJeuId] = useState(jeux[0]?.id ?? "");
  const [statut, setStatut] = useState(true);

  // Étape 2
  const [nbEquipes, setNbEquipes] = useState(8);
  const [dateDebutIso, setDateDebutIso] = useState("");
  const [dateFinIso, setDateFinIso] = useState("");
  const [autoTemplate, setAutoTemplate] = useState<TournoiTemplateType | "">(
    "SINGLE_ELIMINATION"
  );
  const [seeding, setSeeding] = useState<SeedingStrategy>("ORDERED");
  const [bestOf, setBestOf] = useState<number | undefined>(3);

  // Étape 3
  const [teamDraftName, setTeamDraftName] = useState("");
  const [teamNames, setTeamNames] = useState<string[]>([]);
  const [generateImmediately, setGenerateImmediately] = useState(true);

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const effectiveJeuId = jeuId || jeux[0]?.id || "";
  const selectedJeu = jeux.find((j) => j.id === effectiveJeuId);
  const selectedTemplate = templates.find((t) => t.type === autoTemplate);

  const canGoStep2 = nom.trim().length > 0 && effectiveJeuId.length > 0;
  const canGoStep3 =
    nbEquipes >= 2 &&
    (!dateDebutIso || !dateFinIso || dateFinIso >= dateDebutIso);

  const handleNext = () => {
    setError(null);
    if (step === 1) {
      if (!canGoStep2) {
        setError("Renseignez un nom de tournoi et sélectionnez un jeu.");
        return;
      }
      setStep(2);
    } else if (step === 2) {
      if (!canGoStep3) {
        setError(
          "Vérifiez la capacité (>= 2) et que la date de fin est postérieure au début."
        );
        return;
      }
      setStep(3);
    }
  };

  const handleAddTeamDraft = () => {
    const trimmed = teamDraftName.trim();
    if (!trimmed) return;
    if (teamNames.length >= nbEquipes) {
      setError(`Capacité maximale atteinte (${nbEquipes} équipes).`);
      return;
    }
    if (teamNames.some((n) => n.toLowerCase() === trimmed.toLowerCase())) {
      setError("Cette équipe est déjà dans la liste.");
      return;
    }
    setError(null);
    setTeamNames((prev) => [...prev, trimmed]);
    setTeamDraftName("");
  };

  const handleFillSampleTeams = () => {
    setError(null);
    const needed = Math.min(nbEquipes, 8);
    const generated: string[] = [...teamNames];
    let index = 1;
    while (generated.length < needed) {
      const candidate = `Équipe ${index}`;
      if (!generated.some((n) => n.toLowerCase() === candidate.toLowerCase())) {
        generated.push(candidate);
      }
      index++;
    }
    setTeamNames(generated);
  };

  const handleFinish = async (openConsoleAfter: boolean) => {
    setError(null);
    setSubmitting(true);
    try {
      const created = await tournoiApi.createTournament({
        nom: nom.trim(),
        jeuId: effectiveJeuId,
        nbEquipes: Number(nbEquipes),
        statut,
        dateDebut: isoToFrDate(dateDebutIso),
        dateFin: isoToFrDate(dateFinIso),
      });

      for (const teamName of teamNames) {
        await equipeApi.createTeam(created.id, { nom: teamName });
      }

      if (
        generateImmediately &&
        autoTemplate &&
        selectedTemplate &&
        teamNames.length >= selectedTemplate.minTeams
      ) {
        const refreshed = await tournoiApi.getTournament(created.id);
        await generateTournamentRounds(refreshed, {
          template: autoTemplate,
          seeding,
          bestOf,
        });
      }

      await onCreated(
        `Tournoi « ${created.nom} » créé${
          teamNames.length > 0 ? ` avec ${teamNames.length} équipe(s)` : ""
        }.`
      );

      if (openConsoleAfter) {
        router.push(`/tournois/${created.id}`);
      } else {
        setStep(1);
        setNom("");
        setDateDebutIso("");
        setDateFinIso("");
        setTeamNames([]);
        onClose?.();
      }
    } catch (err) {
      setError(
        err instanceof Error ? err.message : "Erreur lors de la création."
      );
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <section className="glass-panel-strong space-y-6 p-4 sm:p-6 md:p-8">
      <div className="flex flex-wrap items-start justify-between gap-4">
        <div>
          <p className="text-[10px] font-semibold tracking-[0.16em] uppercase text-[#000091]">
            Assistant guidé en 3 étapes
          </p>
          <h2 className="mt-1 text-lg font-semibold text-[#11141A]">
            Créer un nouveau tournoi
          </h2>
        </div>

        {onClose && (
          <button
            type="button"
            onClick={onClose}
            className="flex items-center justify-center bg-[#F3F4F7] p-2 text-[#5A6270] hover:bg-white hover:text-[#11141A]"
            aria-label="Fermer l'assistant"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      {/* Stepper */}
      <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
        {STEPS.map((item) => {
          const Icon = item.icon;
          const isCurrent = step === item.id;
          const isDone = step > item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => {
                if (item.id < step) setStep(item.id);
              }}
              className={`flex items-center gap-3 px-4 py-3 text-left transition-colors ${
                isCurrent
                  ? "bg-[#11141A] text-white"
                  : isDone
                    ? "bg-white text-[#000091] hover:bg-[#F3F4F7]"
                    : "bg-[#F3F4F7] text-[#737B89]"
              }`}
            >
              <span
                className={`flex h-7 w-7 shrink-0 items-center justify-center text-xs font-semibold ${
                  isCurrent
                    ? "bg-[#000091] text-white"
                    : isDone
                      ? "bg-[#000091] text-white"
                      : "bg-white text-[#5A6270]"
                }`}
              >
                {isDone ? <Check className="h-3.5 w-3.5" /> : item.id}
              </span>
              <div className="min-w-0">
                <p className="text-[10px] uppercase tracking-wider opacity-75">
                  Étape {item.id}
                </p>
                <p className="truncate text-xs font-semibold">{item.title}</p>
              </div>
              <Icon className="ml-auto h-4 w-4 shrink-0 opacity-70" />
            </button>
          );
        })}
      </div>

      {error && (
        <div className="bg-[#FFF1F2] px-4 py-3 text-xs font-medium text-[#E1000F]">
          {error}
        </div>
      )}

      {/* ÉTAPE 1 : Identité & Jeu */}
      {step === 1 && (
        <div className="space-y-5">
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            <div className="md:col-span-2 space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Nom du tournoi *
              </label>
              <input
                type="text"
                required
                value={nom}
                onChange={(e) => setNom(e.target.value)}
                placeholder="Ex. Tournoi Printemps CND — Rocket League"
                className="w-full bg-white px-4 py-3 text-sm text-[#11141A] focus:outline-none"
              />
            </div>

            <div className="space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Visibilité initiale
              </label>
              <div className="grid grid-cols-2 gap-1 bg-[#ECEEF3] p-1">
                <button
                  type="button"
                  onClick={() => setStatut(true)}
                  className={`py-2.5 text-xs font-semibold uppercase tracking-wider ${
                    statut
                      ? "bg-[#000091] text-white"
                      : "text-[#49505C] hover:bg-white/70"
                  }`}
                >
                  Actif
                </button>
                <button
                  type="button"
                  onClick={() => setStatut(false)}
                  className={`py-2.5 text-xs font-semibold uppercase tracking-wider ${
                    !statut
                      ? "bg-[#11141A] text-white"
                      : "text-[#49505C] hover:bg-white/70"
                  }`}
                >
                  Brouillon
                </button>
              </div>
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
              Jeu de la compétition *
            </label>
            {jeux.length === 0 ? (
              <div className="bg-[#FFF1F2] px-4 py-3 text-xs text-[#E1000F]">
                Aucun jeu enregistré. Créez d&apos;abord un jeu dans l&apos;onglet
                « Jeux &amp; Barèmes ».
              </div>
            ) : (
              <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
                {jeux.map((g) => {
                  const selected = effectiveJeuId === g.id;
                  return (
                    <button
                      key={g.id}
                      type="button"
                      onClick={() => setJeuId(g.id)}
                      className={`flex items-center gap-3 p-3 text-left transition-colors ${
                        selected
                          ? "bg-[#11141A] text-white"
                          : "bg-white text-[#11141A] hover:bg-[#F3F4F7]"
                      }`}
                    >
                      {g.urlImage ? (
                        <img
                          src={g.urlImage}
                          alt={g.titre}
                          className="h-11 w-16 shrink-0 bg-[#E9ECF2] object-cover"
                        />
                      ) : (
                        <div className="flex h-11 w-16 shrink-0 items-center justify-center bg-[#E9ECF2] text-xs font-semibold text-[#5A6270]">
                          JEU
                        </div>
                      )}
                      <div className="min-w-0">
                        <p className="truncate text-sm font-semibold">
                          {g.titre}
                        </p>
                        <p
                          className={`text-[11px] ${
                            selected ? "text-white/75" : "text-[#5A6270]"
                          }`}
                        >
                          {g.baremes.length} règle(s) de points
                        </p>
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}

      {/* ÉTAPE 2 : Capacité, Dates & Format */}
      {step === 2 && (
        <div className="space-y-5">
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            <div className="space-y-2">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Nombre d&apos;équipes max *
              </label>
              <div className="flex flex-wrap gap-1.5">
                {TEAM_PRESETS.map((preset) => (
                  <button
                    key={preset}
                    type="button"
                    onClick={() => setNbEquipes(preset)}
                    className={`px-3 py-2 text-xs font-semibold tabular-nums ${
                      nbEquipes === preset
                        ? "bg-[#000091] text-white"
                        : "bg-white text-[#11141A] hover:bg-[#ECEEF3]"
                    }`}
                  >
                    {preset}
                  </button>
                ))}
                <input
                  type="number"
                  min={2}
                  value={nbEquipes}
                  onChange={(e) =>
                    setNbEquipes(Math.max(2, Number(e.target.value)))
                  }
                  className="w-20 bg-white px-3 py-2 text-xs font-semibold tabular-nums text-[#11141A] focus:outline-none"
                  aria-label="Nombre personnalisé d'équipes"
                />
              </div>
            </div>

            <div className="space-y-2">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Date de début (optionnelle)
              </label>
              <CustomDatePicker
                value={dateDebutIso}
                onChange={setDateDebutIso}
                placeholder="JJ/MM/AAAA"
                variant="white"
              />
            </div>

            <div className="space-y-2">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Date de fin (optionnelle)
              </label>
              <CustomDatePicker
                value={dateFinIso}
                onChange={setDateFinIso}
                minDate={dateDebutIso || undefined}
                placeholder="JJ/MM/AAAA"
                variant="white"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 bg-white/80 p-4 md:grid-cols-3">
            <div className="md:col-span-2 space-y-1.5">
              <label className="block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Format / Template souhaité (optionnel)
              </label>
              <CustomSelect
                value={autoTemplate}
                onChange={(val) =>
                  setAutoTemplate(val as TournoiTemplateType | "")
                }
                variant="muted"
                options={[
                  {
                    value: "",
                    label: "Configurer plus tard dans la console du tournoi",
                  },
                  ...templates.map((t) => ({
                    value: t.type,
                    label: `${t.label} (min ${t.minTeams} éq.)`,
                    hint: t.description,
                  })),
                ]}
              />
              {selectedTemplate && (
                <p className="text-xs text-[#5A6270]">
                  {selectedTemplate.description}
                </p>
              )}
            </div>

            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                  Format de match (BO)
                </label>
                <CustomSelect
                  size="sm"
                  variant="muted"
                  value={bestOf ? String(bestOf) : ""}
                  onChange={(val) => setBestOf(val ? Number(val) : undefined)}
                  options={[
                    { value: "", label: "Libre / Points bruts" },
                    { value: "1", label: "BO1 (1er à 1)" },
                    { value: "3", label: "BO3 (1er à 2)" },
                    { value: "5", label: "BO5 (1er à 3)" },
                    { value: "7", label: "BO7 (1er à 4)" },
                  ]}
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                  Placement initial
                </label>
                <CustomSelect
                  size="sm"
                  variant="muted"
                  value={seeding}
                  onChange={(val) => setSeeding(val as SeedingStrategy)}
                  options={[
                    { value: "ORDERED", label: "Ordre d'inscription" },
                    { value: "RANDOM", label: "Tirage aléatoire" },
                    { value: "BY_POINTS", label: "Par points" },
                  ]}
                />
              </div>
            </div>
          </div>
        </div>
      )}

      {/* ÉTAPE 3 : Équipes de départ (optionnel) & Récapitulatif */}
      {step === 3 && (
        <div className="space-y-5">
          <div className="bg-white p-4 space-y-3">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <p className="text-xs font-semibold uppercase tracking-wider text-[#11141A]">
                  Inscrire des équipes dès maintenant ({teamNames.length} /{" "}
                  {nbEquipes})
                </p>
                <p className="text-xs text-[#5A6270]">
                  Optionnel : chaque équipe recevra automatiquement son blason
                  généré par seed.
                </p>
              </div>
              <button
                type="button"
                onClick={handleFillSampleTeams}
                className="flex items-center gap-1.5 bg-[#F3F4F7] px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-[#11141A] hover:bg-[#ECEEF3]"
              >
                <Sparkles className="h-3.5 w-3.5 text-[#000091]" />
                Pré-remplir {Math.min(nbEquipes, 8)} équipes
              </button>
            </div>

            <div className="flex flex-wrap gap-2 sm:flex-nowrap">
              <input
                type="text"
                value={teamDraftName}
                onChange={(e) => setTeamDraftName(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") {
                    e.preventDefault();
                    handleAddTeamDraft();
                  }
                }}
                placeholder="Nom d'équipe (puis Entrée ou + Ajouter)"
                className="min-w-0 flex-1 bg-[#F3F4F7] px-4 py-2.5 text-sm focus:bg-white focus:outline-none"
              />
              <button
                type="button"
                onClick={handleAddTeamDraft}
                className="flex items-center gap-1.5 bg-[#11141A] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091]"
              >
                <Plus className="h-3.5 w-3.5" />
                Ajouter
              </button>
            </div>

            {teamNames.length > 0 && (
              <div className="flex flex-wrap gap-1.5 pt-1">
                {teamNames.map((tName, idx) => (
                  <span
                    key={tName}
                    className="inline-flex items-center gap-2 bg-[#F3F4F7] px-3 py-1.5 text-xs font-medium text-[#11141A]"
                  >
                    <span className="text-[10px] font-semibold text-[#000091]">
                      #{idx + 1}
                    </span>
                    {tName}
                    <button
                      type="button"
                      onClick={() =>
                        setTeamNames((prev) => prev.filter((x) => x !== tName))
                      }
                      className="text-[#E1000F]"
                      aria-label={`Retirer ${tName}`}
                    >
                      ×
                    </button>
                  </span>
                ))}
              </div>
            )}

            {selectedTemplate && teamNames.length >= selectedTemplate.minTeams && (
              <CustomCheckbox
                checked={generateImmediately}
                onChange={setGenerateImmediately}
                variant="muted"
                className="w-full"
                label={`Générer automatiquement le ${
                  selectedTemplate.generatesAllRoundsAtOnce
                    ? "calendrier"
                    : "Round 1"
                } (${selectedTemplate.label}) juste après la création`}
              />
            )}
          </div>

          {/* Récapitulatif */}
          <div className="grid grid-cols-2 gap-3 bg-[#F6F7FA] p-4 text-xs sm:grid-cols-4">
            <div>
              <p className="text-[10px] uppercase tracking-wider text-[#5A6270]">
                Tournoi
              </p>
              <p className="mt-0.5 break-words font-semibold text-[#11141A]">{nom}</p>
            </div>
            <div>
              <p className="text-[10px] uppercase tracking-wider text-[#5A6270]">
                Jeu
              </p>
              <p className="mt-0.5 font-semibold text-[#11141A]">
                {selectedJeu?.titre ?? "—"}
              </p>
            </div>
            <div>
              <p className="text-[10px] uppercase tracking-wider text-[#5A6270]">
                Capacité
              </p>
              <p className="mt-0.5 font-semibold text-[#11141A]">
                {teamNames.length} / {nbEquipes} équipes
              </p>
            </div>
            <div>
              <p className="text-[10px] uppercase tracking-wider text-[#5A6270]">
                Template
              </p>
              <p className="mt-0.5 font-semibold text-[#11141A]">
                {selectedTemplate?.label ?? "Manuel / Plus tard"}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Navigation bas de l'assistant */}
      <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
        {step > 1 ? (
          <button
            type="button"
            disabled={submitting}
            onClick={() => setStep((s) => (s === 3 ? 2 : 1))}
            className="flex items-center gap-2 bg-white px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-[#11141A] hover:bg-[#ECEEF3]"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Précédent
          </button>
        ) : (
          <span className="text-xs text-[#5A6270]">
            * Champs obligatoires
          </span>
        )}

        <div className="flex flex-wrap items-center gap-2">
          {step < 3 ? (
            <button
              type="button"
              onClick={handleNext}
              disabled={jeux.length === 0}
              className="flex items-center gap-2 bg-[#000091] px-5 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A] disabled:opacity-40"
            >
              Continuer
              <ArrowRight className="h-3.5 w-3.5" />
            </button>
          ) : (
            <>
              <button
                type="button"
                disabled={submitting}
                onClick={() => void handleFinish(false)}
                className="bg-white px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-[#11141A] hover:bg-[#ECEEF3] disabled:opacity-40"
              >
                Créer et rester ici
              </button>
              <button
                type="button"
                disabled={submitting}
                onClick={() => void handleFinish(true)}
                className="flex items-center gap-2 bg-[#000091] px-5 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A] disabled:opacity-40"
              >
                <Check className="h-3.5 w-3.5" />
                {submitting ? "Création..." : "Créer et ouvrir le tournoi"}
              </button>
            </>
          )}
        </div>
      </div>
    </section>
  );
}
