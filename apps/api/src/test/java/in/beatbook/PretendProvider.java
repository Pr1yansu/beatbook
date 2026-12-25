package in.beatbook;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.util.MultiValueMap;
import org.springframework.web.util.UriComponentsBuilder;

/** Plays Google and GitHub: it checks what a real one checks, and answers the same way. */
final class PretendProvider {

    static final String SECRET = "pretend-secret";

    private static final Map<String, Agreed> AGREED = new ConcurrentHashMap<>();
    private static final HttpServer SERVER = start();

    private record Agreed(MultiValueMap<String, String> request, String person) {
    }

    private PretendProvider() {
    }

    static void addSettings(DynamicPropertyRegistry settings) {
        String address = "http://127.0.0.1:" + SERVER.getAddress().getPort();
        for (String provider : new String[] {"google", "github"}) {
            String own = "beatbook.social.providers." + provider;
            settings.add(own + ".id", () -> provider + "-id");
            settings.add(own + ".secret", () -> SECRET);
            settings.add(own + ".page", () -> address + "/agree");
            settings.add(own + ".token", () -> address + "/token");
            settings.add(own + ".person", () -> address + "/person");
        }
    }

    /** Somebody agrees on the provider's page. Returns the code they come back with. */
    static String agree(URI page, String person) {
        String code = UUID.randomUUID().toString();
        AGREED.put(code, new Agreed(UriComponentsBuilder.fromUri(page).build(true).getQueryParams(), person));
        return code;
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/token", PretendProvider::giveToken);
            server.createContext("/person", PretendProvider::givePerson);
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void giveToken(HttpExchange call) throws IOException {
        String body = new String(call.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        var form = UriComponentsBuilder.fromUriString("?" + body).build(true).getQueryParams();
        Agreed agreed = AGREED.get(form.getFirst("code"));
        boolean right = agreed != null
                && SECRET.equals(form.getFirst("client_secret"))
                && agreed.request().getFirst("client_id").equals(form.getFirst("client_id"))
                && sha256(form.getFirst("code_verifier")).equals(agreed.request().getFirst("code_challenge"));
        // GitHub answers 200 when it refuses.
        answer(call, right ? "{\"access_token\": \"" + form.getFirst("code") + "\"}" : "{\"error\": \"bad_code\"}");
    }

    private static void givePerson(HttpExchange call) throws IOException {
        String token = call.getRequestHeaders().getFirst("Authorization").substring("Bearer ".length());
        answer(call, AGREED.remove(token).person());
    }

    private static void answer(HttpExchange call, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        call.getResponseHeaders().add("Content-Type", "application/json");
        call.sendResponseHeaders(200, bytes.length);
        call.getResponseBody().write(bytes);
        call.close();
    }

    static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
