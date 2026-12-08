"use client";

import { CSSProperties, useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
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

const MAX_DROPDOWN_HEIGHT = 256;
const VIEWPORT_MARGIN = 8;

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
  const [menuStyle, setMenuStyle] = useState<CSSProperties | null>(null);
  const rootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);

  const selected = options.find((opt) => opt.value === value);

  const updateMenuPosition = useCallback(() => {
    const trigger = triggerRef.current;
    if (!trigger) return;
    const rect = trigger.getBoundingClientRect();
    const spaceBelow = window.innerHeight - rect.bottom - VIEWPORT_MARGIN;
    const spaceAbove = rect.top - VIEWPORT_MARGIN;
    const openUpward = spaceBelow < 180 && spaceAbove > spaceBelow;
    const availableSpace = Math.max(
      96,
      Math.min(MAX_DROPDOWN_HEIGHT, openUpward ? spaceAbove : spaceBelow)
    );

    if (openUpward) {
      setMenuStyle({
        position: "fixed",
        left: rect.left,
        width: rect.width,
        bottom: window.innerHeight - rect.top + 4,
        maxHeight: availableSpace,
        zIndex: 9999,
      });
    } else {
      setMenuStyle({
        position: "fixed",
        left: rect.left,
        width: rect.width,
        top: rect.bottom + 4,
        maxHeight: availableSpace,
        zIndex: 9999,
      });
    }
  }, []);

  useEffect(() => {
    if (!open) return;

    updateMenuPosition();

    const handlePointerDown = (event: MouseEvent) => {
      const target = event.target as Node;
      const insideTrigger = rootRef.current?.contains(target) ?? false;
      const insideMenu = menuRef.current?.contains(target) ?? false;
      if (!insideTrigger && !insideMenu) {
        setOpen(false);
      }
    };

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    const handleReposition = () => {
      updateMenuPosition();
    };

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleKeyDown);
    window.addEventListener("scroll", handleReposition, true);
    window.addEventListener("resize", handleReposition);
    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleKeyDown);
      window.removeEventListener("scroll", handleReposition, true);
      window.removeEventListener("resize", handleReposition);
    };
  }, [open, updateMenuPosition]);

  const paddingClass = size === "sm" ? "px-3 py-2 text-xs" : "px-4 py-3 text-sm";
  const bgClass =
    variant === "white"
      ? "bg-white hover:bg-[#F9FAFC]"
      : "bg-[#F3F4F7] hover:bg-[#ECEEF3]";

  return (
    <div ref={rootRef} className={`relative ${className}`}>
      <button
        ref={triggerRef}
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

      {open &&
        menuStyle &&
        typeof document !== "undefined" &&
        createPortal(
          <div
            ref={menuRef}
            role="listbox"
            style={menuStyle}
            className="overflow-y-auto border border-[#E2E6EF] bg-white shadow-[0_14px_32px_rgba(17,20,26,0.14)]"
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
          </div>,
          document.body
        )}
    </div>
  );
}
