package in.beatbook.messages;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/customers/{customerId}/messages")
class MessageController {

    private final MessageService messages;

    MessageController(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping
    MessageService.Thread with(@PathVariable UUID customerId) {
        return messages.with(customerId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'OFFICE')")
    @ResponseStatus(HttpStatus.CREATED)
    MessageService.MessageView reply(@PathVariable UUID customerId, @Valid @RequestBody Reply reply) {
        return messages.reply(customerId, reply.text());
    }

    record Reply(@NotBlank(message = "Write a message") @Size(max = 1000) String text) {
    }
}
