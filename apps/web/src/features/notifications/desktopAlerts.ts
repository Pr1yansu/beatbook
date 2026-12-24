import { useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import { linkOf, type Notification as Item } from "./notifications";

const supported = () => typeof window !== "undefined" && "Notification" in window;

/** Browsers only ask after a click, and only once. */
export function useAlertPermission() {
  const [permission, setPermission] = useState(() => (supported() ? Notification.permission : "denied"));
  return { permission, ask: async () => setPermission(await Notification.requestPermission()) };
}

/** Shows what arrived since the page was opened. What was already there is only counted on the bell. */
export function useDesktopAlerts(items: Item[] | undefined) {
  const router = useRouter();
  const known = useRef<Set<string>>(null);

  useEffect(() => {
    if (!items) return;
    const fresh = known.current ? items.filter((item) => !item.readAt && !known.current!.has(item.id)) : [];
    known.current = new Set(items.map((item) => item.id));
    if (!supported() || Notification.permission !== "granted") return;

    for (const item of fresh) {
      // With the same tag, a second open tab replaces the alert instead of adding one.
      const alert = new Notification(item.title, { body: item.body, tag: item.id });
      alert.onclick = () => {
        window.focus();
        router.push(linkOf(item));
        alert.close();
      };
    }
  }, [items, router]);
}
