import type { Metadata } from "next";
import { PeopleList } from "@/features/people/PeopleList";

export const metadata: Metadata = { title: "People" };

export default function PeoplePage() {
  return <PeopleList />;
}
