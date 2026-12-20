package ru.ithub.app;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class NotifyController {
    private static final Logger log = LoggerFactory.getLogger(NotifyController.class);
    private final ArrayDeque<String> messages = new ArrayDeque<>();

    record Notice(@NotBlank @Size(max = 500) String message) {}

    @PostMapping("/notify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public synchronized Map<String, Object> send(@Valid @RequestBody Notice notice) {
        String text = notice.message().replaceAll("\\p{Cntrl}", " ");
        if (messages.size() == 100) messages.removeFirst();
        messages.addLast(Instant.now() + " " + text);
        log.info("УВЕДОМЛЕНИЕ для «Почтовый сервис»: {}", text);
        return Map.of("accepted", true, "count", messages.size());
    }

    @GetMapping("/notifications")
    public synchronized List<String> all() {
        return List.copyOf(messages);
    }
}
