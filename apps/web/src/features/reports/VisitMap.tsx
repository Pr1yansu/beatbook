"use client";

import { useEffect, useRef } from "react";
import type { Map as LeafletMap } from "leaflet";
import "leaflet/dist/leaflet.css";
import { time } from "@/lib/format";
import type { VisitToday } from "./reports";

const outcomes = { ORDERED: "Ordered", CLOSED: "Shop was closed", NO_NEED: "Needed nothing" };

/** Where reps checked in. The same visits are listed under the map, for anyone who cannot use it. */
export function VisitMap({ visits }: { visits: VisitToday[] }) {
  const container = useRef<HTMLDivElement>(null);
  const located = visits.filter((visit) => visit.latitude !== null && visit.longitude !== null);
  // The page refreshes itself, and the map should not jump back unless there is something new to show.
  const key = located.map((visit) => visit.id).join();

  useEffect(() => {
    if (!container.current || located.length === 0) return;
    let map: LeafletMap | undefined;
    let left = false;

    // Leaflet needs a browser, so it is loaded only here.
    import("leaflet").then((leaflet) => {
      if (left || !container.current) return;
      map = leaflet.map(container.current, { scrollWheelZoom: false });
      leaflet
        .tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png", {
          attribution: '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>',
        })
        .addTo(map);
      const places = located.map((visit) => [visit.latitude!, visit.longitude!] as [number, number]);
      located.forEach((visit, index) => {
        const label = document.createElement("span");
        label.textContent = `${visit.customerName}: ${visit.repName}, ${time(visit.checkedInAt)}`;
        leaflet
          .circleMarker(places[index], { radius: 9, color: "#fff", weight: 2, fillColor: "#0b57d0", fillOpacity: 1 })
          .bindTooltip(label)
          .addTo(map!);
      });
      map.fitBounds(places, { padding: [40, 40], maxZoom: 15 });
    });

    return () => {
      left = true;
      map?.remove();
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps -- "key" stands for the visits
  }, [key]);

  return (
    <section className="rounded-[36px] bg-white p-4">
      <h2 className="px-3 pt-3 pb-4 text-xl font-semibold">Where they checked in</h2>
      {located.length === 0 ? (
        <p className="px-3 pb-3 text-muted">No visits with a location yet today.</p>
      ) : (
        <div
          ref={container}
          role="region"
          aria-label="Map of today's visits"
          className="isolate h-80 overflow-hidden rounded-3xl bg-quiet"
        />
      )}
      {visits.length > 0 && (
        <details className="mt-3 px-3">
          <summary className="min-h-11 cursor-pointer content-center font-semibold text-primary">
            Show {visits.length} {visits.length === 1 ? "visit" : "visits"} as a list
          </summary>
          <ul className="grid gap-2 pb-3">
            {visits.map((visit) => (
              <li key={visit.id}>
                {time(visit.checkedInAt)}, {visit.repName} at {visit.customerName}. {outcomes[visit.outcome]}.
              </li>
            ))}
          </ul>
        </details>
      )}
    </section>
  );
}
