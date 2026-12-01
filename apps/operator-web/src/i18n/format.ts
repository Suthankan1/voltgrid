import type { AppLocale } from "./locales";

const BCP47: Record<AppLocale, string> = {
  en: "en-LK",
  si: "si-LK",
  ta: "ta-LK",
};

const COLOMBO = "Asia/Colombo";

/** Exact LKR display using decimal currency formatting (no binary float math). */
export function formatLkr(amount: string | number, locale: AppLocale): string {
  const value = typeof amount === "number" ? amount : Number(amount);
  if (!Number.isFinite(value)) {
    throw new IllegalArgumentError(`Invalid LKR amount: ${amount}`);
  }
  return new Intl.NumberFormat(BCP47[locale], {
    style: "currency",
    currency: "LKR",
    currencyDisplay: "narrowSymbol",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value);
}

export function formatDateTime(isoOrDate: string | Date, locale: AppLocale): string {
  const date = typeof isoOrDate === "string" ? new Date(isoOrDate) : isoOrDate;
  if (Number.isNaN(date.getTime())) {
    throw new IllegalArgumentError(`Invalid datetime: ${isoOrDate}`);
  }
  return new Intl.DateTimeFormat(BCP47[locale], {
    timeZone: COLOMBO,
    dateStyle: "medium",
    timeStyle: "short",
  }).format(date);
}

class IllegalArgumentError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "IllegalArgumentError";
  }
}
