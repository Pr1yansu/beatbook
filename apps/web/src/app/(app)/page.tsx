"use client";

import { useEffect } from "react";
import { useRouter } from "next/navigation";
import { useMe, type Role } from "@/features/session/session";

const startPages: Record<Role, string> = {
  ADMIN: "/today",
  MANAGER: "/today",
  OFFICE: "/orders",
  REP: "/pipeline",
};

/** Sends each role to the page it uses most. */
export default function HomePage() {
  const router = useRouter();
  const { data: user } = useMe();

  useEffect(() => {
    if (user) {
      router.replace(startPages[user.role]);
    }
  }, [user, router]);

  return null;
}
