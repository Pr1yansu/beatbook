"use client";

import { useState } from "react";
import { Avatar } from "@/components/Avatar";
import { Button } from "@/components/Button";
import { Dialog } from "@/components/Dialog";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { PageTitle } from "@/components/PageTitle";
import { QueryStatus } from "@/components/QueryStatus";
import { Tag, type TagLook } from "@/components/Tag";
import { isAdmin, roleNames, useMe, type Role, type User } from "@/features/session/session";
import { RenameCompany } from "@/features/workspaces/RenameCompany";
import { phoneNumber } from "@/lib/format";
import { PersonForm } from "./PersonForm";
import { usePeople, useSetActive, type Person } from "./people";

const roleLooks: Record<Role, TagLook> = { ADMIN: "mint", MANAGER: "violet", OFFICE: "peach", REP: "sky" };

export function PeopleList() {
  const { data: user } = useMe();
  return user && isAdmin(user) ? <People me={user} /> : <Notice>Only admins manage people.</Notice>;
}

function People({ me }: { me: User }) {
  const people = usePeople();
  const setActive = useSetActive();
  const [adding, setAdding] = useState(false);
  const [renaming, setRenaming] = useState(false);
  const [leaving, setLeaving] = useState<Person>();

  return (
    <div className="grid gap-5">
      <PageTitle
        title={people.data ? (people.data.length === 1 ? "1 person" : `${people.data.length} people`) : "People"}
        action={
          !me.shared && (
            <div className="flex flex-wrap gap-3">
              <Button look="quiet" onClick={() => setRenaming(true)}>
                Rename company
              </Button>
              <Button onClick={() => setAdding(true)} className="flex items-center gap-2 pl-4">
                <Icon name="add" /> Add person
              </Button>
            </div>
          )
        }
      >
        {me.shared
          ? "Everybody shares this demo, so its people stay as they are."
          : `Everyone at ${me.company} signs in with a mobile number and a PIN.`}
      </PageTitle>
      {setActive.error && (
        <Notice action={{ label: "Dismiss", onClick: setActive.reset }}>{setActive.error.message}</Notice>
      )}
      <QueryStatus query={people} />
      {people.data && (
        <ul className="grid gap-1 rounded-[36px] bg-white p-3">
          {people.data.map((person) => (
            <li
              key={person.id}
              className="grid grid-cols-[auto_minmax(0,1fr)_auto] items-center gap-x-4 gap-y-1 rounded-2xl bg-row px-4 py-3 md:grid-cols-[auto_minmax(0,2fr)_7rem_minmax(0,1fr)_8rem_8rem]"
            >
              <Avatar name={person.name} />
              <span className="truncate font-semibold">{person.name}</span>
              <Tag look={roleLooks[person.role]}>{roleNames[person.role]}</Tag>
              <span className="col-start-2 truncate text-muted md:col-start-auto">{person.area ?? "All areas"}</span>
              <span className="hidden text-muted md:block">{phoneNumber(person.phone)}</span>
              {person.id !== me.id && !me.shared && (
                <button
                  type="button"
                  className="min-h-11 text-right font-semibold text-primary"
                  onClick={() => (person.active ? setLeaving(person) : setActive.mutate({ id: person.id, active: true }))}
                >
                  {person.active ? "Switch off" : "Switch on"}
                  <span className="sr-only"> {person.name}</span>
                </button>
              )}
            </li>
          ))}
        </ul>
      )}
      {adding && (
        <Dialog title="Add a person" onClose={() => setAdding(false)}>
          <PersonForm onSaved={() => setAdding(false)} />
        </Dialog>
      )}
      {renaming && (
        <Dialog title="Rename your company" onClose={() => setRenaming(false)}>
          <RenameCompany name={me.company} onSaved={() => setRenaming(false)} />
        </Dialog>
      )}
      {leaving && (
        <Dialog title={`Switch off ${leaving.name}?`} onClose={() => setLeaving(undefined)}>
          <p className="text-muted">
            They can no longer sign in, and are signed out within 15 minutes. Their visits and orders stay.
          </p>
          <div className="mt-7 flex flex-wrap gap-3">
            <Button
              look="danger"
              onClick={() => {
                setActive.mutate({ id: leaving.id, active: false });
                setLeaving(undefined);
              }}
            >
              Switch off
            </Button>
            <Button look="quiet" onClick={() => setLeaving(undefined)}>
              Cancel
            </Button>
          </div>
        </Dialog>
      )}
    </div>
  );
}
