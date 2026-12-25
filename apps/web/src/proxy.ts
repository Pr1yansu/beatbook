import { NextResponse, type NextRequest } from "next/server";

/** Pages for people who are not signed in. */
const OUTSIDE = ["/login", "/register", "/register/waiting"];

/**
 * Sends people to the right page early. This is a convenience, not the lock:
 * the API checks the token on every call.
 */
export function proxy(request: NextRequest) {
  const signedIn = request.cookies.has("beatbook_refresh");
  const page = request.nextUrl.pathname;

  if (page === "/demo") {
    return NextResponse.next();
  }
  if (page === "/" && !signedIn) {
    // Whoever is signed in finds their work at this address, everybody else what Beatbook is.
    return NextResponse.rewrite(new URL("/welcome", request.url));
  }
  if (page === "/welcome" || (signedIn && OUTSIDE.includes(page))) {
    return NextResponse.redirect(new URL("/", request.url));
  }
  if (!signedIn && !OUTSIDE.includes(page)) {
    return NextResponse.redirect(new URL("/login", request.url));
  }
  return NextResponse.next();
}

export const config = {
  // Every page. Files and the web app's own API answer for themselves.
  matcher: ["/((?!api/|_next/|art/|product/|favicon.ico|robots.txt|icon).*)"],
};
