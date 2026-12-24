import type { Metadata } from "next";
import { Google_Sans_Flex } from "next/font/google";
import { Providers } from "./providers";
import "./globals.css";

const googleSans = Google_Sans_Flex({
  variable: "--font-google-sans",
  subsets: ["latin"],
  adjustFontFallback: false,
});

export const metadata: Metadata = {
  title: { default: "Beatbook", template: "%s | Beatbook" },
  description: "A sales CRM for distributors and their field reps",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en-IN" className={`${googleSans.variable} antialiased`}>
      <body>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
