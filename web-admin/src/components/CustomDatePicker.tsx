"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { Calendar, ChevronDown, ChevronLeft, ChevronRight, X } from "lucide-react";

interface CustomDatePickerProps {
  value: string; // Format ISO YYYY-MM-DD ou ""
  onChange: (isoDate: string) => void;
  minDate?: string; // Format ISO YYYY-MM-DD
  placeholder?: string;
  variant?: "white" | "muted";
  className?: string;
}

const MONTH_NAMES = [
  "Janvier",
  "Février",
  "Mars",
  "Avril",
  "Mai",
  "Juin",
  "Juillet",
  "Août",
  "Septembre",
  "Octobre",
  "Novembre",
  "Décembre",
];

const WEEKDAYS = ["Lu", "Ma", "Me", "Je", "Ve", "Sa", "Di"];

function parseIso(iso: string): { year: number; month: number; day: number } | null {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso.trim());
  if (!m) return null;
  return {
    year: Number(m[1]),
    month: Number(m[2]) - 1,
    day: Number(m[3]),
  };
}

function toIso(year: number, monthIndex: number, day: number): string {
  const mm = String(monthIndex + 1).padStart(2, "0");
  const dd = String(day).padStart(2, "0");
  return `${year}-${mm}-${dd}`;
}

function formatDisplayFr(iso: string): string {
  const parsed = parseIso(iso);
  if (!parsed) return "";
  const dd = String(parsed.day).padStart(2, "0");
  const mm = String(parsed.month + 1).padStart(2, "0");
  return `${dd}/${mm}/${parsed.year}`;
}

export function CustomDatePicker({
  value,
  onChange,
  minDate,
  placeholder = "Choisir une date",
  variant = "white",
  className = "",
}: CustomDatePickerProps) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);

  const today = useMemo(() => new Date(), []);
  const todayIso = toIso(today.getFullYear(), today.getMonth(), today.getDate());

  const initialParsed = parseIso(value) ?? parseIso(minDate ?? "") ?? {
    year: today.getFullYear(),
    month: today.getMonth(),
    day: today.getDate(),
  };

  const [viewYear, setViewYear] = useState(initialParsed.year);
  const [viewMonth, setViewMonth] = useState(initialParsed.month);

  useEffect(() => {
    const parsed = parseIso(value);
    if (parsed) {
      setViewYear(parsed.year);
      setViewMonth(parsed.month);
    }
  }, [value]);

  useEffect(() => {
    if (!open) return;

    const handlePointerDown = (event: MouseEvent) => {
      if (rootRef.current && !rootRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") setOpen(false);
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  const calendarDays = useMemo(() => {
    const firstDayOfMonth = new Date(viewYear, viewMonth, 1);
    const startWeekday = (firstDayOfMonth.getDay() + 6) % 7; // 0 = Lundi
    const daysInMonth = new Date(viewYear, viewMonth + 1, 0).getDate();

    const cells: Array<{ day: number | null; iso: string | null }> = [];
    for (let i = 0; i < startWeekday; i++) {
      cells.push({ day: null, iso: null });
    }
    for (let d = 1; d <= daysInMonth; d++) {
      cells.push({ day: d, iso: toIso(viewYear, viewMonth, d) });
    }
    return cells;
  }, [viewYear, viewMonth]);

  const goPrevMonth = () => {
    if (viewMonth === 0) {
      setViewMonth(11);
      setViewYear((y) => y - 1);
    } else {
      setViewMonth((m) => m - 1);
    }
  };

  const goNextMonth = () => {
    if (viewMonth === 11) {
      setViewMonth(0);
      setViewYear((y) => y + 1);
    } else {
      setViewMonth((m) => m + 1);
    }
  };

  const bgClass =
    variant === "white"
      ? "bg-white hover:bg-[#F9FAFC]"
      : "bg-[#F3F4F7] hover:bg-[#ECEEF3]";

  return (
    <div ref={rootRef} className={`relative ${className}`}>
      <div
        className={`flex w-full items-center justify-between gap-2 px-4 py-3 text-sm transition-colors ${bgClass} ${
          open ? "ring-1 ring-[#000091] bg-white" : ""
        }`}
      >
        <button
          type="button"
          onClick={() => setOpen((prev) => !prev)}
          className="flex flex-1 items-center gap-2.5 text-left focus:outline-none"
        >
          <Calendar className="h-4 w-4 shrink-0 text-[#000091]" />
          <span
            className={`tabular-nums ${
              value ? "font-medium text-[#11141A]" : "text-[#737B89]"
            }`}
          >
            {value ? formatDisplayFr(value) : placeholder}
          </span>
        </button>

        <div className="flex items-center gap-1.5">
          {value && (
            <button
              type="button"
              onClick={() => onChange("")}
              className="p-0.5 text-[#737B89] hover:text-[#E1000F]"
              aria-label="Effacer la date"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
          <button
            type="button"
            onClick={() => setOpen((prev) => !prev)}
            className="text-[#5A6270] focus:outline-none"
            aria-label="Ouvrir le calendrier"
          >
            <ChevronDown
              className={`h-4 w-4 transition-transform duration-150 ${
                open ? "rotate-180 text-[#000091]" : ""
              }`}
            />
          </button>
        </div>
      </div>

      {open && (
        <div className="absolute left-0 z-50 mt-1 w-[min(20rem,calc(100vw-2rem))] bg-white p-3 sm:w-72 sm:p-4 shadow-[0_14px_32px_rgba(17,20,26,0.16)] ring-1 ring-[#E2E6EF]">
          {/* Navigation mois / année */}
          <div className="mb-3 flex items-center justify-between">
            <button
              type="button"
              onClick={goPrevMonth}
              className="bg-[#F3F4F7] p-1.5 text-[#11141A] hover:bg-[#ECEEF3]"
              aria-label="Mois précédent"
            >
              <ChevronLeft className="h-4 w-4" />
            </button>
            <span className="text-xs font-semibold uppercase tracking-wider text-[#11141A]">
              {MONTH_NAMES[viewMonth]} {viewYear}
            </span>
            <button
              type="button"
              onClick={goNextMonth}
              className="bg-[#F3F4F7] p-1.5 text-[#11141A] hover:bg-[#ECEEF3]"
              aria-label="Mois suivant"
            >
              <ChevronRight className="h-4 w-4" />
            </button>
          </div>

          {/* En-têtes jours */}
          <div className="mb-1 grid grid-cols-7 gap-1 text-center">
            {WEEKDAYS.map((wd) => (
              <span
                key={wd}
                className="py-1 text-[10px] font-semibold uppercase text-[#737B89]"
              >
                {wd}
              </span>
            ))}
          </div>

          {/* Grille des jours */}
          <div className="grid grid-cols-7 gap-1">
            {calendarDays.map((cell, idx) => {
              if (!cell.day || !cell.iso) {
                return <span key={`empty-${idx}`} className="h-11 sm:h-8" />;
              }
              const disabled = Boolean(minDate && cell.iso < minDate);
              const isSelected = cell.iso === value;
              const isToday = cell.iso === todayIso;

              return (
                <button
                  key={cell.iso}
                  type="button"
                  disabled={disabled}
                  onClick={() => {
                    onChange(cell.iso!);
                    setOpen(false);
                  }}
                  className={`cible-compacte h-11 text-xs font-medium tabular-nums transition-colors sm:h-8 disabled:cursor-not-allowed disabled:opacity-30 ${
                    isSelected
                      ? "bg-[#000091] font-semibold text-white"
                      : isToday
                        ? "bg-[#E9ECF2] font-semibold text-[#000091] hover:bg-[#000091] hover:text-white"
                        : "text-[#11141A] hover:bg-[#F3F4F7]"
                  }`}
                >
                  {cell.day}
                </button>
              );
            })}
          </div>

          {/* Actions rapides */}
          <div className="mt-3 flex items-center justify-between border-t border-[#ECEEF3] pt-3">
            <button
              type="button"
              disabled={Boolean(minDate && todayIso < minDate)}
              onClick={() => {
                onChange(todayIso);
                setOpen(false);
              }}
              className="text-[11px] font-semibold uppercase tracking-wider text-[#000091] hover:underline disabled:opacity-40"
            >
              Aujourd&apos;hui
            </button>
            <button
              type="button"
              onClick={() => {
                onChange("");
                setOpen(false);
              }}
              className="text-[11px] font-medium uppercase tracking-wider text-[#5A6270] hover:text-[#E1000F]"
            >
              Effacer
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
