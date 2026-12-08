"use client";

import { Check } from "lucide-react";

interface CustomCheckboxProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  label: string;
  variant?: "white" | "muted" | "transparent";
  disabled?: boolean;
  className?: string;
}

export function CustomCheckbox({
  checked,
  onChange,
  label,
  variant = "white",
  disabled = false,
  className = "",
}: CustomCheckboxProps) {
  const containerBg =
    variant === "white"
      ? "bg-white hover:bg-[#F9FAFC] px-4 py-3"
      : variant === "muted"
        ? "bg-[#F6F7FA] hover:bg-[#ECEEF3] px-3.5 py-2.5"
        : "bg-transparent py-1";

  return (
    <button
      type="button"
      role="checkbox"
      aria-checked={checked}
      disabled={disabled}
      onClick={() => !disabled && onChange(!checked)}
      className={`group flex items-center gap-3 text-left transition-colors focus:outline-none disabled:cursor-not-allowed disabled:opacity-50 ${containerBg} ${className}`}
    >
      <span
        aria-hidden="true"
        className={`flex h-4 w-4 shrink-0 items-center justify-center transition-colors ${
          checked
            ? "bg-[#000091] text-white ring-1 ring-[#000091]"
            : "bg-white text-transparent ring-1 ring-[#B8C0D0] group-hover:ring-[#000091]"
        }`}
      >
        <Check className="h-3 w-3 stroke-[3]" />
      </span>
      <span className="text-xs font-medium text-[#11141A]">{label}</span>
    </button>
  );
}
