/**
 * Plays Google, GitHub, Facebook and Resend for the browser tests, so they need no keys and no network.
 * It checks what the real ones check. Everything it has to remember is inside the code it hands out.
 */
import { createHash } from "node:crypto";
import { createServer } from "node:http";

const SECRET = "pretend";

const pack = (value) => Buffer.from(JSON.stringify(value)).toString("base64url");
const unpack = (text) => JSON.parse(Buffer.from(text, "base64url").toString());
const escape = (text) => text.replaceAll("&", "&amp;").replaceAll('"', "&quot;").replaceAll("<", "&lt;");

/** The page where the real ones would ask for a password. */
function agree(query) {
  const hidden = ["state", "redirect_uri", "code_challenge"].map(
    (name) => `<input type="hidden" name="${name}" value="${escape(query.get(name))}">`,
  );
  return `<!doctype html><html lang="en"><meta charset="utf-8"><title>Pretend provider</title><h1>Who are you?</h1>
    <form action="/back">${hidden.join("")}<label>Account <input name="account"></label>
    <button name="agree" value="yes">Agree</button> <button name="agree" value="">Cancel</button></form></html>`;
}

function back(query) {
  const address = new URL(query.get("redirect_uri"));
  address.searchParams.set("state", query.get("state"));
  if (query.get("agree")) {
    address.searchParams.set("code", pack({ account: query.get("account"), challenge: query.get("code_challenge") }));
  } else {
    address.searchParams.set("error", "access_denied");
  }
  return address.href;
}

function token(form) {
  const { account, challenge } = unpack(form.get("code"));
  const shown = createHash("sha256").update(form.get("code_verifier")).digest("base64url");
  const right = shown === challenge && form.get("client_secret") === SECRET;
  return right ? { access_token: pack({ account }) } : { error: "invalid_grant" };
}

/** The three give different fields. Having all of them at once does no harm. */
function person(authorization) {
  const { account } = unpack(authorization.replace("Bearer ", ""));
  return { sub: account, id: account, email: account, email_verified: true, login: account, name: account };
}

/** Every mail that was sent, for the tests to read. */
const mails = [];

createServer(async (request, response) => {
  const url = new URL(request.url, "http://localhost");
  let body = "";
  for await (const part of request) body += part;

  if (url.pathname === "/agree") {
    response.setHeader("Content-Type", "text/html").end(agree(url.searchParams));
  } else if (url.pathname === "/back") {
    response.writeHead(302, { Location: back(url.searchParams) }).end();
  } else if (url.pathname === "/token") {
    response.setHeader("Content-Type", "application/json").end(JSON.stringify(token(new URLSearchParams(body))));
  } else if (url.pathname === "/person") {
    response.setHeader("Content-Type", "application/json").end(JSON.stringify(person(request.headers.authorization)));
  } else if (url.pathname === "/emails") {
    if (request.method === "POST") mails.push(JSON.parse(body));
    response.setHeader("Content-Type", "application/json").end(JSON.stringify(mails));
  } else {
    // Browsers ask for an icon as well.
    response.writeHead(404).end();
  }
}).listen(9400, () => console.log("Pretend provider is ready"));
