import type { NextConfig } from "next";

const config: NextConfig = {
  // Avoid buffering incremental SSE updates.
  compress: false,
};
export default config;
