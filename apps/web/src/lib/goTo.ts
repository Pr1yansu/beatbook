/**
 * Loads a page from scratch. Used whenever somebody signs in or out, for two reasons: nothing of whoever was here
 * before stays in memory, and Next.js would otherwise show the "/" it remembers, which is another page for visitors.
 */
export const goTo = (path: string) => window.location.assign(path);
