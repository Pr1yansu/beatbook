package in.beatbook.chaos;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The phone's connection. About one request in three goes wrong in some way. */
class BadNetwork {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(3)).build();

    private final URI api;
    private final String mobile;
    private final Random random;
    private final Journal journal;
    private String token;

    BadNetwork(URI api, String mobile, Random random, Journal journal) {
        this.api = api;
        this.mobile = mobile;
        this.random = random;
        this.journal = journal;
    }

    void signIn() {
        try {
            HttpResponse<String> reply = send(request("/auth/login", Map.of("phone", mobile, "pin", World.PIN)));
            token = JSON.readTree(reply.body()).path("accessToken").asString();
        } catch (IOException e) {
            throw new IllegalStateException("Could not sign in " + mobile, e);
        }
    }

    /** Sends the orders and returns an answer for each. Throws if the phone never got to hear them. */
    Map<UUID, Answer> push(List<PhoneOrder> orders) throws IOException {
        HttpRequest request = request("/sync/push",
                Map.of("operations", orders.stream().map(PhoneOrder::toOperation).toList()));

        return switch (Fault.pick(random)) {
            case NONE -> answers(timed(request));
            case NEVER_ARRIVES -> {
                journal.fault(Fault.NEVER_ARRIVES);
                throw new IOException("The request got lost");
            }
            case REPLY_LOST -> {
                send(request);
                journal.fault(Fault.REPLY_LOST);
                throw new IOException("The reply got lost");
            }
            case CUT_OFF -> {
                var pending = HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString());
                pause(random.nextInt(1, 40));
                pending.cancel(true);
                journal.fault(Fault.CUT_OFF);
                throw new IOException("The connection was cut");
            }
            case SENT_TWICE -> {
                HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding());
                journal.fault(Fault.SENT_TWICE);
                yield answers(timed(request));
            }
            case LATE_COPY -> {
                // Turns up again after newer orders from the same phone.
                int delay = random.nextInt(300, 3000);
                Thread.startVirtualThread(() -> {
                    pause(delay);
                    HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding());
                });
                journal.fault(Fault.LATE_COPY);
                yield answers(timed(request));
            }
        };
    }

    private HttpResponse<String> timed(HttpRequest request) throws IOException {
        long start = System.nanoTime();
        HttpResponse<String> reply = send(request);
        if (reply.statusCode() == 200) {
            journal.took(Duration.ofNanos(System.nanoTime() - start));
        }
        return reply;
    }

    private static Map<UUID, Answer> answers(HttpResponse<String> reply) throws IOException {
        if (reply.statusCode() != 200) {
            throw new IOException("The server answered " + reply.statusCode() + ": " + reply.body());
        }
        Map<UUID, Answer> answers = new HashMap<>();
        for (JsonNode answer : JSON.readTree(reply.body()).path("answers")) {
            answers.put(UUID.fromString(answer.path("id").asString()),
                    new Answer(answer.path("status").asString(), answer.path("message").asString(null)));
        }
        return answers;
    }

    private HttpRequest request(String path, Object body) {
        var request = HttpRequest.newBuilder(api.resolve(path)).timeout(TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return request.build();
    }

    private static HttpResponse<String> send(HttpRequest request) throws IOException {
        try {
            return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(e);
        }
    }

    private static void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
