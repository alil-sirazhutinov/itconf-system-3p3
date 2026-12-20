package ru.ithub.app;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;

@Component
class ConferenceClient {
    private static final Logger log = LoggerFactory.getLogger(ConferenceClient.class);
    private final RestClient people;
    private final RestClient notifications;

    ConferenceClient(@Value("${app.people-url}") String peopleUrl,
                     @Value("${app.notify-url}") String notifyUrl) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(2000);
        people = RestClient.builder().requestFactory(factory).baseUrl(peopleUrl).build();
        notifications = RestClient.builder().requestFactory(factory).baseUrl(notifyUrl).build();
    }

    boolean hasSpeaker(long id) {
        try {
            people.get().uri("/speakers/{id}", id).retrieve().toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "speakers недоступен", e);
        }
    }

    void send(String text) {
        try {
            notifications.post().uri("/notify").body(Map.of("message", text))
                .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            // Отказ почтового сервиса не отменяет уже сохранённое изменение.
            log.warn("Уведомление не отправлено: {}", e.getMessage());
        }
    }
}
