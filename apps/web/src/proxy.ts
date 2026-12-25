import { NextResponse, type NextRequest } from "next/server";

/**
 * Sends people to the right page early. This is a convenience, not the lock:
 * the API checks the token on every call.
 */
export function proxy(request: NextRequest) {
  const signedIn = request.cookies.has("beatbook_refresh");
  const outside = ["/login", "/register", "/register/waiting"].includes(request.nextUrl.pathname);

  if (!signedIn && !outside) {
    return NextResponse.redirect(new URL("/login", request.url));
  }
  if (signedIn && outside) {
    return NextResponse.redirect(new URL("/", request.url));
  }
  return NextResponse.next();
}

export const config = {
  // Every page. Files and the web app's own API answer for themselves.
  matcher: ["/((?!api/|_next/|art/|favicon.ico|icon).*)"],
};
