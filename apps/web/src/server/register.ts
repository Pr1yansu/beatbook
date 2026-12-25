import "server-only";
import { cookies } from "next/headers";

/** Shows that this browser registered a company, so it may ask what has become of it. */
const RECEIPT = "beatbook_receipt";

const THIRTY_DAYS = 30 * 24 * 60 * 60;

export async function keepReceipt(receipt: string) {
  (await cookies()).set(RECEIPT, receipt, {
    httpOnly: true,
    secure: process.env.NODE_ENV === "production",
    sameSite: "lax",
    path: "/",
    maxAge: THIRTY_DAYS,
  });
}

export const readReceipt = async () => (await cookies()).get(RECEIPT)?.value;
export const hasReceipt = async () => (await cookies()).has(RECEIPT);
export const dropReceipt = async () => void (await cookies()).delete(RECEIPT);
