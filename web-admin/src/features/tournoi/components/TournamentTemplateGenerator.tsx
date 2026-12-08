"use client";

import { useState } from "react";
import { ArrowRight, Play, RotateCcw, Trophy } from "lucide-react";
import { CustomCheckbox } from "@/components/CustomCheckbox";
import { MatchDto } from "@/features/match/types";
import {
  SeedingStrategy,
  TournoiDetailDto,
  TournoiTemplateInfoDto,
  TournoiTemplateType,
  TournamentGenerationResultDto,
} from "../types";
import {
  generateNextTournamentRound,
  generateTournamentRounds,
} from "../utils/tournamentGenerator";

interface TournamentTemplateGeneratorProps {
  tournoi: TournoiDetailDto;
  matches: MatchDto[];
  templates: TournoiTemplateInfoDto[];
  selectedTemplate: TournoiTemplateType;
  onTemplateChange: (template: TournoiTemplateType) => void;
  selectedBestOf: number | undefined;
  onBestOfChange: (bestOf: number | undefined) => void;
  onGenerated: (
    result: TournamentGenerationResultDto
  ) => Promise<void>;
  onError: (err: unknown) => void;
}

const CATEGORY_LABELS: Record<string, string> = {
  ALL: "Tous",
  ELIMINATION: "Élimination",
  CHAMPIONNAT: "Championnat",
  POULES: "Poules",
  HYBRIDE: "Poules + Playoffs",
  SUISSE: "Suisse",
  MULTI_EQUIPES: "Battle Royale / FFA",
};

const BO_OPTIONS: Array<{ label: string; value: number | undefined }> = [
  { label: "Libre", value: undefined },
  { label: "BO1", value: 1 },
  { label: "BO3", value: 3 },
  { label: "BO5", value: 5 },
  { label: "BO7", value: 7 },
];

export function TournamentTemplateGenerator({
  tournoi,
  matches,
  templates,
  selectedTemplate,
  onTemplateChange,
  selectedBestOf,
  onBestOfChange,
  onGenerated,
  onError,
}: TournamentTemplateGeneratorProps) {
  const [categoryFilter, setCategoryFilter] = useState("ALL");
  const [seeding, setSeeding] = useState<SeedingStrategy>("ORDERED");
  const [resetExistingRounds, setResetExistingRounds] = useState(false);
  const [groupCount, setGroupCount] = useState(2);
  const [qualifiersPerGroup, setQualifiersPerGroup] = useState(2);
  const [swissRounds, setSwissRounds] = useState(3);
  const [teamsPerMatch, setTeamsPerMatch] = useState(4);
  const [ffaRounds, setFfaRounds] = useState(3);
  const [ffaQualifiers, setFfaQualifiers] = useState<number | "">("");
  const [busy, setBusy] = useState(false);
  const [lastResult, setLastResult] =
    useState<TournamentGenerationResultDto | null>(null);

  const currentTemplate = templates.find((t) => t.type === selectedTemplate);
  const teamCount = tournoi.equipes.length;
  const hasEnoughTeams = currentTemplate
    ? teamCount >= currentTemplate.minTeams
    : teamCount >= 2;

  const filteredTemplates =
    categoryFilter === "ALL"
      ? templates
      : templates.filter((t) => t.category === categoryFilter);

  const categories = [
    "ALL",
    ...Array.from(new Set(templates.map((t) => t.category))),
  ];

  const isGroupTemplate =
    selectedTemplate === "GROUP_STAGE" ||
    selectedTemplate === "GROUP_STAGE_KNOCKOUT";
  const isHybridTemplate = selectedTemplate === "GROUP_STAGE_KNOCKOUT";
  const isSwissTemplate = selectedTemplate === "SWISS_SYSTEM";
  const isFfaTemplate = selectedTemplate === "FFA_LOBBIES";

  const handleGenerateInitial = async () => {
    setBusy(true);
    try {
      const result = await generateTournamentRounds(tournoi, {
        template: selectedTemplate,
        seeding,
        bestOf: selectedBestOf,
        resetExistingRounds,
        groupCount: isGroupTemplate ? groupCount : undefined,
        qualifiersPerGroup: isHybridTemplate ? qualifiersPerGroup : undefined,
        swissRounds: isSwissTemplate ? swissRounds : undefined,
        teamsPerMatch: isFfaTemplate ? teamsPerMatch : undefined,
        ffaRounds: isFfaTemplate ? ffaRounds : undefined,
      });
      setLastResult(result);
      setResetExistingRounds(false);
      await onGenerated(result);
    } catch (err) {
      onError(err);
    } finally {
      setBusy(false);
    }
  };

  const handleGenerateNextRound = async () => {
    setBusy(true);
    try {
      const result = await generateNextTournamentRound(tournoi, matches, {
        template: selectedTemplate,
        bestOf: selectedBestOf,
        groupCount: isHybridTemplate ? groupCount : undefined,
        qualifiersPerGroup: isHybridTemplate ? qualifiersPerGroup : undefined,
        swissRounds: isSwissTemplate ? swissRounds : undefined,
        ffaQualifiers:
          isFfaTemplate && ffaQualifiers !== ""
            ? Number(ffaQualifiers)
            : undefined,
      });
      setLastResult(result);
      await onGenerated(result);
    } catch (err) {
      onError(err);
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="glass-panel-strong space-y-6 p-4 sm:p-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <p className="text-[10px] font-semibold uppercase tracking-[0.14em] text-[#000091]">
            Générateur guidé par template
          </p>
          <h2 className="mt-0.5 text-base font-semibold text-[#11141A]">
            1. Choisissez le format de compétition
          </h2>
        </div>
        <span className="bg-white px-3 py-1.5 text-xs font-semibold text-[#11141A]">
          {teamCount} équipe{teamCount > 1 ? "s" : ""} prête
          {teamCount > 1 ? "s" : ""}
        </span>
      </div>

      {/* Filtres par catégorie */}
      <div className="flex flex-wrap gap-1.5">
        {categories.map((cat) => (
          <button
            key={cat}
            type="button"
            onClick={() => setCategoryFilter(cat)}
            className={`px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider transition-colors ${
              categoryFilter === cat
                ? "bg-[#11141A] text-white"
                : "bg-white text-[#5A6270] hover:text-[#11141A]"
            }`}
          >
            {CATEGORY_LABELS[cat] ?? cat}
          </button>
        ))}
      </div>

      {/* Grille visuelle des templates */}
      <div className="grid grid-cols-1 gap-2.5 md:grid-cols-2">
        {filteredTemplates.map((tpl) => {
          const isSelected = tpl.type === selectedTemplate;
          const compatible = teamCount >= tpl.minTeams;
          return (
            <button
              key={tpl.type}
              type="button"
              onClick={() => onTemplateChange(tpl.type)}
              className={`flex flex-col justify-between p-4 text-left transition-colors ${
                isSelected
                  ? "bg-[#11141A] text-white"
                  : "bg-white text-[#11141A] hover:bg-[#F3F4F7]"
              } ${!compatible ? "opacity-60" : ""}`}
            >
              <div className="flex items-start justify-between gap-2">
                <p className="min-w-0 break-words text-sm font-semibold">{tpl.label}</p>
                <span
                  className={`shrink-0 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wider ${
                    isSelected
                      ? "bg-[#000091] text-white"
                      : "bg-[#F3F4F7] text-[#5A6270]"
                  }`}
                >
                  Min {tpl.minTeams} éq.
                </span>
              </div>
              <p
                className={`mt-1.5 text-xs leading-relaxed ${
                  isSelected ? "text-white/80" : "text-[#5A6270]"
                }`}
              >
                {tpl.description}
              </p>
            </button>
          );
        })}
      </div>

      {/* 2. Options rapides en pilules */}
      <div className="grid grid-cols-1 gap-4 bg-white/85 p-4 md:grid-cols-2">
        <div className="space-y-2">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
            2. Placement initial (Seeding)
          </p>
          <div className="grid grid-cols-3 gap-1.5">
            {(
              [
                { id: "ORDERED", label: "Ordre d'ajout" },
                { id: "RANDOM", label: "Aléatoire" },
                { id: "BY_POINTS", label: "Par points" },
              ] as const
            ).map((opt) => (
              <button
                key={opt.id}
                type="button"
                onClick={() => setSeeding(opt.id)}
                className={`px-3 py-2 text-xs font-medium ${
                  seeding === opt.id
                    ? "bg-[#000091] text-white"
                    : "bg-[#F3F4F7] text-[#11141A] hover:bg-[#E9ECF2]"
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-2">
          <p className="text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
            3. Format de manche (Best-Of)
          </p>
          <div className="grid grid-cols-5 gap-1.5">
            {BO_OPTIONS.map((opt) => (
              <button
                key={opt.label}
                type="button"
                onClick={() => onBestOfChange(opt.value)}
                className={`px-2 py-2 text-xs font-semibold ${
                  selectedBestOf === opt.value
                    ? "bg-[#000091] text-white"
                    : "bg-[#F3F4F7] text-[#11141A] hover:bg-[#E9ECF2]"
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* Paramètres spécifiques si nécessaires */}
      {(isGroupTemplate || isSwissTemplate || isFfaTemplate) && (
        <div className="grid grid-cols-1 gap-3 bg-white p-4 sm:grid-cols-3">
          {isGroupTemplate && (
            <div>
              <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Nombre de poules
              </label>
              <input
                type="number"
                min={2}
                max={Math.max(2, Math.floor(teamCount / 2))}
                value={groupCount}
                onChange={(e) => setGroupCount(Number(e.target.value))}
                className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
              />
            </div>
          )}

          {isHybridTemplate && (
            <div>
              <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Qualifiés par poule
              </label>
              <input
                type="number"
                min={1}
                value={qualifiersPerGroup}
                onChange={(e) => setQualifiersPerGroup(Number(e.target.value))}
                className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
              />
            </div>
          )}

          {isSwissTemplate && (
            <div>
              <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                Nombre de rondes suisses
              </label>
              <input
                type="number"
                min={1}
                value={swissRounds}
                onChange={(e) => setSwissRounds(Number(e.target.value))}
                className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
              />
            </div>
          )}

          {isFfaTemplate && (
            <>
              <div>
                <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                  Équipes par lobby
                </label>
                <input
                  type="number"
                  min={2}
                  value={teamsPerMatch}
                  onChange={(e) => setTeamsPerMatch(Number(e.target.value))}
                  className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                  Manches initiales
                </label>
                <input
                  type="number"
                  min={1}
                  value={ffaRounds}
                  onChange={(e) => setFfaRounds(Number(e.target.value))}
                  className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] font-semibold uppercase tracking-wider text-[#5A6270]">
                  Top K finale (round suivant)
                </label>
                <input
                  type="number"
                  min={2}
                  placeholder="Toutes"
                  value={ffaQualifiers}
                  onChange={(e) =>
                    setFfaQualifiers(
                      e.target.value ? Number(e.target.value) : ""
                    )
                  }
                  className="w-full bg-[#F3F4F7] px-3 py-2 text-sm focus:outline-none"
                />
              </div>
            </>
          )}
        </div>
      )}

      {!hasEnoughTeams && currentTemplate && (
        <div className="bg-[#FFF1F2] px-4 py-2.5 text-xs font-medium text-[#E1000F]">
          Inscrivez encore {currentTemplate.minTeams - teamCount} équipe(s) dans
          l&apos;étape 1 pour utiliser « {currentTemplate.label} ».
        </div>
      )}

      <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
        {tournoi.rounds.length > 0 ? (
          <CustomCheckbox
            checked={resetExistingRounds}
            onChange={setResetExistingRounds}
            label={`Remplacer les ${tournoi.rounds.length} round(s) existant(s)`}
            variant="transparent"
          />
        ) : (
          <span className="text-xs text-[#5A6270]">
            Les matchs seront générés immédiatement et prêts pour la saisie des
            scores.
          </span>
        )}

        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            disabled={
              busy ||
              !hasEnoughTeams ||
              (tournoi.rounds.length > 0 && !resetExistingRounds)
            }
            onClick={() => void handleGenerateInitial()}
            className="flex items-center gap-2 bg-[#11141A] px-5 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#000091] disabled:opacity-40"
          >
            {resetExistingRounds ? (
              <RotateCcw className="h-3.5 w-3.5" />
            ) : (
              <Play className="h-3.5 w-3.5" />
            )}
            {currentTemplate?.generatesAllRoundsAtOnce
              ? "Générer le calendrier"
              : "Générer le Round 1"}
          </button>

          {currentTemplate?.supportsNextRound && tournoi.rounds.length > 0 && (
            <button
              type="button"
              disabled={busy || !hasEnoughTeams}
              onClick={() => void handleGenerateNextRound()}
              className="flex items-center gap-2 bg-[#000091] px-5 py-2.5 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#11141A] disabled:opacity-40"
            >
              <ArrowRight className="h-3.5 w-3.5" />
              Générer le round suivant
            </button>
          )}
        </div>
      </div>

      {lastResult && (
        <div className="space-y-2 bg-white p-4">
          {lastResult.tournamentFinished && lastResult.champion && (
            <div className="flex items-center gap-2 bg-[#000091] px-4 py-2.5 text-xs font-semibold uppercase tracking-wider text-white">
              <Trophy className="h-4 w-4" />
              Champion : {lastResult.champion.nom}
            </div>
          )}
          <p className="text-xs font-semibold text-[#11141A]">
            {lastResult.message}
          </p>
          {lastResult.summaries.length > 0 && (
            <ul className="max-h-36 space-y-1 overflow-y-auto text-xs text-[#49505C]">
              {lastResult.summaries.map((line, i) => (
                <li key={i} className="bg-[#F6F7FA] px-3 py-1.5">
                  {line}
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </section>
  );
}
