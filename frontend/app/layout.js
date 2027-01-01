import "./globals.css";

export const metadata = {
  title: "팀플랜",
  description: "팀 프로젝트의 업무를 나누고 진행 상황을 확인하는 서비스",
};

export default function RootLayout({ children }) {
  return (
    <html lang="ko">
      <body>{children}</body>
    </html>
  );
}
