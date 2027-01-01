const backendUrl = process.env.BACKEND_URL ?? "http://127.0.0.1:8080";

/** @type {import('next').NextConfig} */
const nextConfig = {
  // AI 지침은 루트의 CLAUDE.md만 쓰므로 AGENTS.md를 자동으로 만들지 않는다
  agentRules: false,
  experimental: { agentUpgrade: false },

  // 브라우저는 Next.js만 부르고, /api 요청은 백엔드로 그대로 전달한다
  async rewrites() {
    return [{ source: "/api/:path*", destination: `${backendUrl}/api/:path*` }];
  },
};

export default nextConfig;
