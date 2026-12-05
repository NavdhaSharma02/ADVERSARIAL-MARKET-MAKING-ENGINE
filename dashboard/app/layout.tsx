import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Orchid · Market Making & Risk Intelligence",
  description: "Orchid is an independent, simulation-only market-making and risk research terminal built for Yubi Problem 3.",
};
export default function Layout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <head><link rel="icon" type="image/svg+xml" href="/orchid-mark.svg" /></head>
      <body>{children}</body>
    </html>
  );
}
