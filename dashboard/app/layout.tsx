import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Adversarial Market-Making Engine",
  description: "An independent, simulation-only market-making research terminal for Yubi Problem 3.",
};
export default function Layout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <head><link rel="icon" type="image/svg+xml" href="/amme-mark.svg" /></head>
      <body>{children}</body>
    </html>
  );
}
