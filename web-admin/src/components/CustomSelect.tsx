"use client";

import { useEffect, useRef, useState } from "react";
import { Check, ChevronDown } from "lucide-react";

export interface CustomSelectOption {
  value: string;
  label: string;
  hint?: string;
}

interface CustomSelectProps {
  value: string;
  onChange: (value: string) => void;
  options: CustomSelectOption[];
  placeholder?: string;
  disabled?: boolean;
  size?: "sm" | "md";
  variant?: "white" | "muted";
  className?: string;
  ariaLabel?: string;
}

export function CustomSelect({
  value,
  onChange,
  options,
  placeholder = "Sélectionner...",
  disabled = false,
  size = "md",
  variant = "muted",
  className = "",
  ariaLabel,
}: CustomSelectProps) {
  const [open, setOpen] = useState(false);
  const rootRef = useRef<HTMLDivElement>(null);

  const selected = options.find((opt) => opt.value === value);

  useEffect(() => {
    if (!open) return;

    const handlePointerDown = (event: MouseEvent) => {
      if (rootRef.current && !rootRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  const paddingClass = size === "sm" ? "px-3 py-2 text-xs" : "px-4 py-3 text-sm";
  const bgClass =
    variant === "white"
      ? "bg-white hover:bg-[#F9FAFC]"
      : "bg-[#F3F4F7] hover:bg-[#ECEEF3]";

  return (
    <div ref={rootRef} className={`relative ${className}`}>
      <button
        type="button"
        disabled={disabled}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={open}
        onClick={() => !disabled && setOpen((prev) => !prev)}
        className={`flex w-full items-center justify-between gap-3 text-left font-medium text-[#11141A] transition-colors focus:outline-none disabled:cursor-not-allowed disabled:opacity-50 ${paddingClass} ${bgClass} ${
          open ? "ring-1 ring-[#000091] bg-white" : ""
        }`}
      >
        <span className={`truncate ${selected ? "text-[#11141A]" : "text-[#737B89]"}`}>
          {selected ? selected.label : placeholder}
        </span>
        <ChevronDown
          className={`h-4 w-4 shrink-0 text-[#5A6270] transition-transform duration-150 ${
            open ? "rotate-180 text-[#000091]" : ""
          }`}
        />
      </button>

      {open && (
        <div
          role="listbox"
          className="absolute left-0 right-0 z-50 mt-1 max-h-64 overflow-y-auto bg-white shadow-[0_14px_32px_rgba(17,20,26,0.14)] ring-1 ring-[#E2E6EF]"
        >
          {options.length === 0 ? (
            <div className="px-4 py-3 text-xs text-[#737B89]">
              Aucune option disponible
            </div>
          ) : (
            options.map((opt) => {
              const isSelected = opt.value === value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  role="option"
                  aria-selected={isSelected}
                  onClick={() => {
                    onChange(opt.value);
                    setOpen(false);
                  }}
                  className={`flex w-full items-start justify-between gap-3 px-4 py-2.5 text-left transition-colors ${
                    isSelected
                      ? "bg-[#000091] text-white"
                      : "bg-white text-[#11141A] hover:bg-[#F3F4F7]"
                  }`}
                >
                  <div className="min-w-0">
                    <p
                      className={`truncate ${
                        size === "sm" ? "text-xs" : "text-sm"
                      } font-medium`}
                    >
                      {opt.label}
                    </p>
                    {opt.hint && (
                      <p
                        className={`mt-0.5 text-[11px] ${
                          isSelected ? "text-white/80" : "text-[#5A6270]"
                        }`}
                      >
                        {opt.hint}
                      </p>
                    )}
                  </div>
                  {isSelected && (
                    <Check className="mt-0.5 h-3.5 w-3.5 shrink-0 text-white" />
                  )}
                </button>
              );
            })
          )}
        </div>
      )}
    </div>
  );
}
