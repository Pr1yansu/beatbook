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
  // What a shared link looks like in a chat or on LinkedIn.
  openGraph: { siteName: "Beatbook", type: "website", images: { url: "/product/share.jpg", width: 1200, height: 630 } },
  twitter: { card: "summary_large_image" },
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
