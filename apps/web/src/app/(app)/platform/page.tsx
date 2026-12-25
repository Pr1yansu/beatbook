import type { Metadata } from "next";
import { Platform } from "@/features/platform/Platform";

export const metadata: Metadata = { title: "Platform" };

export default function PlatformPage() {
  return <Platform />;
}
