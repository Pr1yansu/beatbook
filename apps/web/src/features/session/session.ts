import { useQuery } from "@tanstack/react-query";
import { api } from "@/lib/api";

export type Role = "ADMIN" | "MANAGER" | "OFFICE" | "REP";

export type User = {
  id: string;
  name: string;
  phone: string;
  role: Role;
  area: string | null;
  company: string;
  /** Runs Beatbook itself, and looks after all companies. */
  platformOwner: boolean;
  /** Everybody knows this person's PIN, as in the public demo. */
  shared: boolean;
};

export const roleNames: Record<Role, string> = {
  ADMIN: "Admin",
  MANAGER: "Manager",
  OFFICE: "Office",
  REP: "Sales rep",
};

export function useMe() {
  return useQuery({ queryKey: ["me"], queryFn: () => api<User>("/me"), staleTime: Infinity });
}

export const signIn = (credentials: { phone: string; pin: string }) => api<User>("/session", "POST", credentials);

export const signOut = () => api<void>("/session", "DELETE");

/** These only hide what would be refused. The API makes the actual decision. */
export const seesReports = (user: User) => user.role === "MANAGER" || user.role === "ADMIN";
export const seesOrders = (user: User) => user.role !== "REP";
export const movesOrders = (user: User) => user.role === "OFFICE" || user.role === "ADMIN";
export const settlesConflicts = (user: User) => user.role === "MANAGER";
export const plansRoutes = (user: User) => user.role === "MANAGER";
export const isAdmin = (user: User) => user.role === "ADMIN";
export const canSeePipeline = (user: User) => user.role !== "OFFICE";
export const canChangeLeads = (user: User) => user.role === "MANAGER" || user.role === "REP";
