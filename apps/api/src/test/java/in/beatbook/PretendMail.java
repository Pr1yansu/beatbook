package in.beatbook;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import org.springframework.test.context.DynamicPropertyRegistry;

/** Plays the service that delivers mail, and keeps what it was given. */
final class PretendMail {

    static final String OWNER = "owner@beatbook.test";

    private static final BlockingQueue<String> DELIVERED = new LinkedBlockingQueue<>();
    private static final BlockingQueue<String> REFUSED = new LinkedBlockingQueue<>();
    private static final HttpServer SERVER = start();
    private static volatile boolean broken;

    private PretendMail() {
    }

    static void addSettings(DynamicPropertyRegistry settings) {
        settings.add("RESEND_API_KEY", () -> "test-mail-key");
        settings.add("PLATFORM_OWNER_EMAIL", () -> OWNER);
        settings.add("beatbook.mail.address", () -> "http://127.0.0.1:" + SERVER.getAddress().getPort() + "/emails");
    }

    static void reset() {
        broken = false;
        DELIVERED.clear();
        REFUSED.clear();
    }

    static void breakDown() {
        broken = true;
    }

    static void repair() {
        broken = false;
    }

    /** The next mail as it was sent, in JSON. Null when none comes. */
    static String next() throws InterruptedException {
        return DELIVERED.poll(5, TimeUnit.SECONDS);
    }

    static String nextRefused() throws InterruptedException {
        return REFUSED.poll(5, TimeUnit.SECONDS);
    }

    static boolean isQuiet() throws InterruptedException {
        return DELIVERED.poll(300, TimeUnit.MILLISECONDS) == null;
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/emails", PretendMail::take);
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void take(HttpExchange call) throws IOException {
        String mail = new String(call.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        boolean right = "Bearer test-mail-key".equals(call.getRequestHeaders().getFirst("Authorization"))
                && call.getRequestHeaders().getFirst("Idempotency-Key") != null;
        boolean taken = right && !broken;
        call.sendResponseHeaders(taken ? 200 : 503, -1);
        call.close();
        (taken ? DELIVERED : REFUSED).add(mail);
    }
}
