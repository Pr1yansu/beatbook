const rupeeFormat = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 });
const exactFormat = new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR" });
const clockFormat = new Intl.DateTimeFormat("en-IN", { hour: "numeric", minute: "2-digit" });
const dayFormat = new Intl.DateTimeFormat("en-IN", { day: "numeric", month: "short" });
const monthFormat = new Intl.DateTimeFormat("en-IN", { month: "short", year: "numeric" });
const timeFormat = new Intl.DateTimeFormat("en-IN", { day: "numeric", month: "short", hour: "numeric", minute: "2-digit" });

export const rupees = (value: number) => rupeeFormat.format(value);

/** For totals, where a fraction only distracts. */
export const wholeRupees = (paise: number) => rupees(Math.round(paise / 100));

/** Orders are kept in paise, so that totals never lose a fraction. */
export const paise = (value: number) => (value % 100 === 0 ? rupees(value / 100) : exactFormat.format(value / 100));

export const monthAndYear = (iso: string) => monthFormat.format(new Date(iso));

export const shortDate = (iso: string) => dayFormat.format(new Date(iso));

export const time = (iso: string) => clockFormat.format(new Date(iso));

export const dateAndTime = (iso: string) => timeFormat.format(new Date(iso));

/** 9822055501 → 98220 55501 */
export const phoneNumber = (phone: string) => `${phone.slice(0, 5)} ${phone.slice(5)}`;

/** Calendar days, so last night counts as yesterday even if it was an hour ago. */
export function daysSince(iso: string, now = new Date()) {
  const midnight = (date: Date) => Date.UTC(date.getFullYear(), date.getMonth(), date.getDate());
  return Math.round((midnight(now) - midnight(new Date(iso))) / 86_400_000);
}

export function relativeDay(iso: string) {
  const days = daysSince(iso);
  if (days <= 0) return "Today";
  if (days === 1) return "Yesterday";
  return `${days} days ago`;
}
