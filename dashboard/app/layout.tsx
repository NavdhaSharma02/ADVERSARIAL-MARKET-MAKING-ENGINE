import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "AMME · Quant Terminal",
  description: "Adaptive market making simulation terminal",
};
export default function Layout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
