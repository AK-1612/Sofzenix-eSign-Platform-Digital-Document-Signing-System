import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Sofzenix eSign",
  description: "Secure digital document signing platform"
};

export default function RootLayout({
  children
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
