package in.beatbook.identity.companies;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import in.beatbook.identity.CompanyAsked;
import in.beatbook.identity.companies.CompanyRequests.Request;
import in.beatbook.mail.Mail;
import in.beatbook.mail.Mailer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

/** Tells whoever runs Beatbook about a new request. The mail leads to the page where they decide. */
@Component
class OwnerMail {

    private static final Logger log = LoggerFactory.getLogger(OwnerMail.class);

    private final CompanyRequests requests;
    private final Mailer mailer;
    private final TaskScheduler scheduler;
    private final String owner;
    private final URI webUrl;

    OwnerMail(CompanyRequests requests, Mailer mailer, TaskScheduler scheduler,
            @Value("${beatbook.owner-email}") String owner, @Value("${beatbook.social.web-url}") URI webUrl) {
        this.requests = requests;
        this.mailer = mailer;
        this.scheduler = scheduler;
        this.owner = owner;
        this.webUrl = webUrl;
    }

    /** Runs once the request is saved, on the scheduler's thread, so nobody waits for a mail. */
    @TransactionalEventListener
    void sendNow(CompanyAsked asked) {
        scheduler.schedule(this::sendAll, Instant.now());
    }

    /** Also when the API starts, for mails that failed and for requests from before there was a key. */
    @EventListener(ApplicationReadyEvent.class)
    void sendAll() {
        if (!mailer.isSetUp() || owner.isBlank()) {
            log.info("No mail is set up, so new companies only show up on the page Requests");
            return;
        }
        for (Request request : requests.withoutMail()) {
            try {
                mailer.send(about(request));
                requests.mailed(request.id());
            } catch (RuntimeException e) {
                log.warn("Could not send the mail about request {}: {}", request.id(), e.getMessage());
            }
        }
    }

    private Mail about(Request request) {
        String page = webUrl + "/requests";
        String title = request.company() + " wants to join Beatbook";
        String phone = "+91 " + request.phone().substring(0, 5) + " " + request.phone().substring(5);
        var facts = Stream.of(request.person(), phone, request.label()).filter(fact -> fact != null).toList();

        String text = title + "\n\n" + String.join("\n", facts) + "\n\nApprove or decline it here: " + page;
        String html = """
                <div style="font-family:Arial,sans-serif;max-width:480px;padding:32px;border-radius:28px;background:#f0f4f9;color:#1f1f1f">
                <h1 style="margin:0 0 16px;font-size:24px;line-height:1.3">%s</h1>
                <p style="margin:0 0 28px;font-size:16px;line-height:1.6">%s</p>
                <a href="%s" style="display:inline-block;padding:14px 26px;border-radius:99px;background:#0b57d0;color:#ffffff;font-size:16px;font-weight:bold;text-decoration:none">Approve or decline</a>
                </div>""".formatted(escape(title), facts.stream().map(OwnerMail::escape).collect(Collectors.joining("<br>")),
                escape(page));
        return new Mail(owner, title, text, html, request.id().toString());
    }

    /** People choose these names themselves, so they could hold HTML. */
    private static String escape(String text) {
        return HtmlUtils.htmlEscape(text);
    }
}
