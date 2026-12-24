import type { UseQueryResult } from "@tanstack/react-query";
import { Notice } from "./Notice";

/** What to show while a page has no data yet, or when it could not be refreshed. */
export function QueryStatus({ query }: { query: UseQueryResult }) {
  if (query.error) {
    return <Notice action={{ label: "Try again", onClick: () => query.refetch() }}>{query.error.message}</Notice>;
  }
  return query.data === undefined ? <p className="text-muted">Loading…</p> : null;
}
