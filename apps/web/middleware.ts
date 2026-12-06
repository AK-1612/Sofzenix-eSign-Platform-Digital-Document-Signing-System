import { NextRequest, NextResponse } from "next/server";

// Routes that do not require authentication
const PUBLIC_PATHS = new Set(["/login", "/register", "/forgot-password"]);
// Guest signing and QR verification are always public
const SIGN_PREFIX = "/sign/";
const VERIFY_PREFIX = "/verify/";

export function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;

  // Always allow public paths and the signing/verification flows
  if (PUBLIC_PATHS.has(pathname) || pathname.startsWith(SIGN_PREFIX) || pathname.startsWith(VERIFY_PREFIX)) {
    return NextResponse.next();
  }

  // The token lives in localStorage (client-side only), so we can't read it
  // in the edge middleware directly. We use a lightweight session cookie that
  // the login/register pages set alongside localStorage, so the middleware
  // can gate server-side navigation without exposing the JWT value.
  const sessionCookie = request.cookies.get("sofzenix.session");
  if (!sessionCookie?.value) {
    const loginUrl = request.nextUrl.clone();
    loginUrl.pathname = "/login";
    loginUrl.searchParams.set("next", pathname);
    return NextResponse.redirect(loginUrl);
  }

  return NextResponse.next();
}

export const config = {
  matcher: [
    /*
     * Match all paths except Next.js internals and static files.
     */
    "/((?!_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)"
  ]
};
