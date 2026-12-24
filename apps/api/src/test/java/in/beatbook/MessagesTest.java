package in.beatbook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class MessagesTest extends ApiTest {

    private UUID org;
    private String numberId;
    private String office;
    private String shop;

    @BeforeEach
    void connectWhatsApp() {
        org = createOrganization("Pune West Distributors");
        numberId = connect(org);
        office = tokenFor(org, "OFFICE");
        shop = read(post("/customers", office, """
                {"name": "Sharma Kirana", "ownerName": "Anil Sharma", "phone": "9822055501"}"""), "$.id");
    }

    @Test
    void confirmingAnOrderTellsTheShop() throws Exception {
        String rep = tokenFor(org, "REP");
        String oil = read(post("/products", tokenFor(org, "ADMIN"), """
                {"name": "Sunflower oil", "pack": "1 L", "category": "OIL", "pricePaise": 14200, "stock": 50}"""), "$.id");
        UUID order = UUID.randomUUID();
        put("/orders/" + order, rep, """
                {"customerId": "%s", "placedAt": "%s", "lines": [{"productId": "%s", "quantity": 12}]}"""
                .formatted(shop, Instant.now(), oil));
        assertThat(thread()).bodyJson().extractingPath("$.messages").asArray().isEmpty();

        for (int press = 0; press < 2; press++) {
            put("/orders/" + order + "/status", office, """
                    {"status": "CONFIRMED"}""");
        }

        assertThat(thread()).bodyJson().extractingPath("$.messages[*].body").asArray()
                .containsExactly("Anil Sharma ji, your order for ₹1,704 is confirmed.");
        waitForStatus("SENT");
    }

    @Test
    void aReplyIsStoredOnceHoweverOftenItArrives() throws Exception {
        String message = incoming(numberId, "wamid.1", "Please send before 10 am");

        assertThat(webhook(message, sign(message))).hasStatusOk();
        assertThat(webhook(message, sign(message))).hasStatusOk();

        assertThat(thread()).bodyJson().extractingPath("$.messages[*].body").asArray()
                .containsExactly("Please send before 10 am");
    }

    @Test
    void anUnsignedOrChangedCallIsRefused() throws Exception {
        String message = incoming(numberId, "wamid.2", "Send 500 packs");

        assertThat(webhook(message, null)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(webhook(message.replace("500", "900"), sign(message))).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(thread()).bodyJson().extractingPath("$.messages").asArray().isEmpty();
    }

    @Test
    void theOfficeCanOnlyReplyForADay() throws Exception {
        assertThat(reply("Hello")).hasStatus(HttpStatus.CONFLICT);

        String message = incoming(numberId, "wamid.3", "Is my order ready?");
        webhook(message, sign(message));
        assertThat(thread()).bodyJson().extractingPath("$.canReply").isEqualTo(true);
        assertThat(reply("Yes, it leaves at 9")).hasStatus(HttpStatus.CREATED);

        clock.advance(Duration.ofHours(25));
        assertThat(post("/customers/" + shop + "/messages", tokenFor(org, "OFFICE"), """
                {"text": "Hello"}""")).hasStatus(HttpStatus.CONFLICT);
    }

    @Test
    void messagesStayWithTheNumberTheyWereSentTo() throws Exception {
        UUID other = createOrganization("Nashik Traders");
        String message = incoming(connect(other), "wamid.4", "For Nashik");
        assertThat(webhook(message, sign(message))).hasStatusOk();

        assertThat(thread()).bodyJson().extractingPath("$.messages").asArray().isEmpty();
        assertThat(get("/customers/" + shop + "/messages", tokenFor(other, "OFFICE"))).hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void metaCanProveTheAddress() {
        String path = "/webhooks/whatsapp?hub.mode=subscribe&hub.challenge=42&hub.verify_token=";

        assertThat(api.get().uri(path + "test-verify-token")).hasStatusOk().hasBodyTextEqualTo("42");
        assertThat(api.get().uri(path + "guess")).hasStatus(HttpStatus.FORBIDDEN);
    }

    private String connect(UUID organization) {
        String id = "number-" + organization;
        asOwner().sql("insert into whatsapp_account (org_id, phone_number_id, display_number) values (?, ?, '020 5550 0140')")
                .params(organization, id).update();
        return id;
    }

    private MvcTestResult thread() {
        return get("/customers/" + shop + "/messages", office);
    }

    private MvcTestResult reply(String text) {
        return post("/customers/" + shop + "/messages", office, """
                {"text": "%s"}""".formatted(text));
    }

    private void waitForStatus(String status) throws InterruptedException {
        for (int i = 0; i < 50 && !read(thread(), "$.messages[0].status").equals(status); i++) {
            Thread.sleep(100);
        }
        assertThat(thread()).bodyJson().extractingPath("$.messages[0].status").isEqualTo(status);
    }

    private static String incoming(String numberId, String id, String text) {
        return """
                {"entry": [{"changes": [{"value": {
                  "metadata": {"phone_number_id": "%s"},
                  "messages": [{"from": "919822055501", "id": "%s", "timestamp": "%d", "type": "text",
                                "text": {"body": "%s"}}]}}]}]}"""
                .formatted(numberId, id, Instant.now().getEpochSecond(), text);
    }

    private MvcTestResult webhook(String body, String signature) {
        var request = api.post().uri("/webhooks/whatsapp").contentType(MediaType.APPLICATION_JSON).content(body);
        if (signature != null) {
            request.header("X-Hub-Signature-256", signature);
        }
        return request.exchange();
    }

    private static String sign(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("test-app-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }
}
