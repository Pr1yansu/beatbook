"use client";

import { useId, useState } from "react";
import { inputLook } from "@/components/Field";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { useReps } from "@/features/pipeline/leads";
import { plansRoutes, useMe } from "@/features/session/session";
import { DayRoute } from "./DayRoute";
import { todaysWeekday, useRoute, weekdays } from "./routes";

export function RoutePlanner() {
  const { data: user } = useMe();
  return user && plansRoutes(user) ? <Planner /> : <Notice>Only managers plan routes.</Notice>;
}

function Planner() {
  const reps = useReps(true);
  const [chosenRep, setChosenRep] = useState<string>();
  const [weekday, setWeekday] = useState(todaysWeekday);
  const selectId = useId();
  const repId = chosenRep ?? reps.data?.[0]?.id;

  return (
    <div className="grid grid-cols-1 gap-5">
      <PageTitle title="Routes">The rep&apos;s phone gets a change on its next sync.</PageTitle>
      <QueryStatus query={reps} />
      {repId && (
        <>
          <div className="flex flex-wrap items-end gap-4 rounded-[36px] bg-white p-6">
            <div className="w-64">
              <label htmlFor={selectId} className="mb-1.5 block font-medium">
                Rep
              </label>
              <select
                id={selectId}
                value={repId}
                onChange={(event) => setChosenRep(event.target.value)}
                className={inputLook}
              >
                {reps.data?.map((rep) => (
                  <option key={rep.id} value={rep.id}>
                    {rep.name}
                  </option>
                ))}
              </select>
            </div>
            <div role="group" aria-label="Day" className="flex flex-wrap gap-1">
              {weekdays.map((name, index) => (
                <button
                  key={name}
                  type="button"
                  aria-pressed={weekday === index + 1}
                  onClick={() => setWeekday(index + 1)}
                  className={`min-h-12 min-w-14 rounded-full px-4 font-semibold ${
                    weekday === index + 1 ? "bg-primary text-white" : "bg-surface text-muted hover:bg-quiet"
                  }`}
                >
                  {name.slice(0, 3)}
                </button>
              ))}
            </div>
          </div>
          <LoadedRoute key={`${repId} ${weekday}`} repId={repId} weekday={weekday} />
        </>
      )}
    </div>
  );
}

function LoadedRoute({ repId, weekday }: { repId: string; weekday: number }) {
  const route = useRoute(repId, weekday);
  return route.data ? <DayRoute repId={repId} weekday={weekday} saved={route.data} /> : <QueryStatus query={route} />;
}
