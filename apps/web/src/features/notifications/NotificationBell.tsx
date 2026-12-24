"use client";

import { useState } from "react";
import Link from "next/link";
import { Dialog } from "@/components/Dialog";
import { Icon } from "@/components/Icon";
import { Notice } from "@/components/Notice";
import { QueryStatus } from "@/components/QueryStatus";
import { dateAndTime } from "@/lib/format";
import { useAlertPermission, useDesktopAlerts } from "./desktopAlerts";
import { linkOf, lookOf, useMarkRead, useNotifications, type Notification } from "./notifications";

export function NotificationBell() {
  const [open, setOpen] = useState(false);
  const { data } = useNotifications();
  const markRead = useMarkRead();
  useDesktopAlerts(data?.items);
  const unread = data?.unread ?? 0;

  function close() {
    setOpen(false);
    if (unread > 0 && data) markRead.mutate(data.items[0]);
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        aria-label={unread > 0 ? `Notifications, ${unread} new` : "Notifications"}
        className="relative grid size-11 shrink-0 place-items-center rounded-full text-muted hover:bg-quiet"
      >
        <Icon name="bell" />
        {unread > 0 && (
          <span
            aria-hidden
            className="absolute -top-0.5 -right-0.5 grid h-5 min-w-5 place-items-center rounded-full bg-danger px-1 text-xs font-bold text-white"
          >
            {unread > 99 ? "99+" : unread}
          </span>
        )}
      </button>
      {open && (
        <Dialog title="Notifications" onClose={close}>
          <NotificationList onOpen={close} />
        </Dialog>
      )}
    </>
  );
}

function NotificationList({ onOpen }: { onOpen: () => void }) {
  const notifications = useNotifications();
  const { permission, ask } = useAlertPermission();

  return (
    <div className="grid gap-4">
      {permission === "default" && (
        <Notice look="info" action={{ label: "Turn on", onClick: ask }}>
          Get an alert on this computer, even while you work in another window.
        </Notice>
      )}
      <QueryStatus query={notifications} />
      {notifications.data?.items.length === 0 && <p className="text-muted">Nothing yet. New orders show up here.</p>}
      <ul className="grid gap-1">
        {notifications.data?.items.map((notification) => (
          <Row key={notification.id} notification={notification} onOpen={onOpen} />
        ))}
      </ul>
    </div>
  );
}

function Row({ notification, onOpen }: { notification: Notification; onOpen: () => void }) {
  const { icon, colour } = lookOf(notification);
  return (
    <li>
      <Link
        href={linkOf(notification)}
        onClick={onOpen}
        className={`flex gap-3.5 rounded-3xl p-3.5 hover:bg-quiet ${notification.readAt ? "" : "bg-surface"}`}
      >
        <span className={`grid size-11 shrink-0 place-items-center rounded-full ${colour}`}>
          <Icon name={icon} size={22} />
        </span>
        <span className="min-w-0">
          <span className="block font-semibold break-words">
            {notification.title}
            {!notification.readAt && <span className="sr-only"> (new)</span>}
          </span>
          <span className="block break-words text-muted">{notification.body}</span>
          <span className="block text-sm text-muted">{dateAndTime(notification.createdAt)}</span>
        </span>
      </Link>
    </li>
  );
}
