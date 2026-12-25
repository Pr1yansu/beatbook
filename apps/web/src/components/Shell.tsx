"use client";

import { useEffect, useRef } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useConflicts } from "@/features/conflicts/conflicts";
import { NotificationBell } from "@/features/notifications/NotificationBell";
import { DemoBar } from "@/features/demo/DemoBar";
import { useWaiting } from "@/features/requests/requests";
import { goTo } from "@/lib/goTo";
import {
  canSeePipeline,
  isAdmin,
  plansRoutes,
  roleNames,
  seesOrders,
  seesReports,
  settlesConflicts,
  signOut,
  useMe,
  type User,
} from "@/features/session/session";
import { Avatar } from "./Avatar";
import { Icon, type IconName } from "./Icon";
import { Logo } from "./Logo";
import { Notice } from "./Notice";

/** The frame around every signed-in page. Pages inside it can count on the user being loaded. */
export function Shell({ children }: { children: React.ReactNode }) {
  const me = useMe();

  if (me.error) {
    return (
      <main className="mx-auto max-w-lg p-6 pt-24">
        <Notice action={{ label: "Try again", onClick: () => me.refetch() }}>{me.error.message}</Notice>
      </main>
    );
  }
  if (!me.data) {
    return <p className="p-10 text-muted">Loading…</p>;
  }

  return (
    <div className="lg:grid lg:min-h-dvh lg:grid-cols-[268px_minmax(0,1fr)]">
      <header className="flex flex-wrap items-center justify-between gap-3 p-4 lg:sticky lg:top-0 lg:h-dvh lg:flex-col lg:flex-nowrap lg:items-stretch lg:justify-start lg:p-3 lg:pt-6">
        <div className="flex min-w-0 flex-1 items-center justify-between gap-2 lg:mb-7 lg:flex-none lg:pl-3">
          <Logo company={me.data.company} />
          <NotificationBell />
        </div>
        <Navigation user={me.data} />
        <Profile user={me.data} />
      </header>
      <main className="min-w-0 p-4 pt-0 lg:p-5 lg:pt-8 lg:pl-2">
        {me.data.shared && <DemoBar user={me.data} />}
        {children}
      </main>
    </div>
  );
}

function Navigation({ user }: { user: User }) {
  return (
    <nav
      aria-label="Main"
      className="order-last -mx-4 flex w-screen gap-1.5 overflow-x-auto px-4 lg:order-none lg:mx-0 lg:w-full lg:flex-col lg:overflow-visible lg:px-0"
    >
      {user.platformOwner && (
        <>
          <NavTitle>All companies</NavTitle>
          <NavLink href="/platform" icon="sales" label="Overview" />
          <NavLink href="/companies" icon="companies" label="Companies" />
          <RequestsLink />
          <NavTitle>Your company</NavTitle>
        </>
      )}
      {seesReports(user) && <NavLink href="/today" icon="home" label="Today" />}
      {seesReports(user) && <NavLink href="/sales" icon="sales" label="Sales" />}
      {seesOrders(user) && <NavLink href="/orders" icon="orders" label="Orders" />}
      {canSeePipeline(user) && <NavLink href="/pipeline" icon="pipeline" label="Pipeline" />}
      <NavLink href="/customers" icon="customers" label="Customers" />
      {plansRoutes(user) && <NavLink href="/routes" icon="route" label="Routes" />}
      {settlesConflicts(user) && <ConflictsLink />}
      {seesOrders(user) && <NavLink href="/products" icon="products" label="Products" />}
      {isAdmin(user) && <NavLink href="/people" icon="customers" label="People" />}
      {isAdmin(user) && <NavLink href="/chaos" icon="lab" label="Chaos lab" />}
    </nav>
  );
}

function ConflictsLink() {
  const conflicts = useConflicts();
  return <NavLink href="/conflicts" icon="conflict" label="Conflicts" badge={conflicts.data?.length} />;
}

function RequestsLink() {
  return <NavLink href="/requests" icon="check" label="Requests" badge={useWaiting()} />;
}

/** Whoever runs Beatbook also works in a company, so their menu has two parts. On a phone it is one row without titles. */
function NavTitle({ children }: { children: React.ReactNode }) {
  return <p className="hidden px-5 pt-4 pb-1 text-sm font-semibold text-muted first:pt-0 lg:block">{children}</p>;
}

type NavLinkProps = { href: string; icon: IconName; label: string; badge?: number };

function NavLink({ href, icon, label, badge = 0 }: NavLinkProps) {
  const active = usePathname().startsWith(href);
  const link = useRef<HTMLAnchorElement>(null);

  // On a phone the menu scrolls sideways, so bring the current page into view.
  useEffect(() => {
    if (active) link.current?.scrollIntoView({ block: "nearest", inline: "center" });
  }, [active]);

  return (
    <Link
      ref={link}
      href={href}
      aria-current={active ? "page" : undefined}
      className={`flex min-h-13 shrink-0 items-center gap-3.5 rounded-full px-5 transition-colors ${
        active ? "bg-selected font-semibold text-on-sky" : "font-medium text-muted hover:bg-quiet"
      }`}
    >
      <Icon name={icon} />
      {label}
      {badge > 0 && (
        <span className="relative ml-auto grid size-7 place-items-center rounded-full bg-danger text-sm font-bold text-white">
          {badge}
          <span className="sr-only"> waiting</span>
        </span>
      )}
    </Link>
  );
}

function Profile({ user }: { user: User }) {
  async function leave() {
    await signOut().catch(() => {});
    goTo("/login");
  }

  return (
    <div className="flex items-center gap-2 rounded-full bg-white p-1.5 lg:mt-auto lg:p-2">
      <Link href="/account" title="How you sign in" className="flex min-w-0 flex-1 items-center gap-2 rounded-full">
        <Avatar name={user.name} />
        <span className="hidden min-w-0 lg:block">
          <span className="block truncate font-semibold">{user.name}</span>
          <span className="block truncate text-[13px] text-muted">
            {[roleNames[user.role], user.area].filter(Boolean).join(", ")}
          </span>
        </span>
      </Link>
      <button
        type="button"
        onClick={leave}
        aria-label="Sign out"
        title="Sign out"
        className="grid size-11 shrink-0 place-items-center rounded-full text-muted hover:bg-surface"
      >
        <Icon name="logout" size={20} />
      </button>
    </div>
  );
}
