package ru.ithub.app;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/talks")
public class TalkController {
    record Input(@Positive long speakerId, @NotBlank @Size(max = 200) String title,
                 @NotBlank @Size(max = 80) String section, @Positive int minutes, boolean approved) {}
    record Talk(long id, long speakerId, String title, String section, int minutes, boolean approved) {}

    private static final Logger log = LoggerFactory.getLogger(TalkController.class);
    private static final String KEY = "talks:all";
    private static final RowMapper<Talk> ROW = (rs, i) -> new Talk(
        rs.getLong("id"), rs.getLong("speaker_id"), rs.getString("title"),
        rs.getString("section"), rs.getInt("minutes"), rs.getBoolean("approved"));

    private final JdbcTemplate db;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final ConferenceClient client;

    public TalkController(JdbcTemplate db, StringRedisTemplate redis,
                          ObjectMapper json, ConferenceClient client) {
        this.db = db;
        this.redis = redis;
        this.json = json;
        this.client = client;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> all() throws JsonProcessingException {
        try {
            String cached = redis.opsForValue().get(KEY);
            if (cached != null) return ResponseEntity.ok().header("X-Cache", "HIT").body(cached);
        } catch (DataAccessException e) {
            log.warn("Redis недоступен, читаем из базы");
        }
        String list = json.writeValueAsString(db.query("SELECT * FROM talks ORDER BY id", ROW));
        try {
            redis.opsForValue().set(KEY, list, Duration.ofSeconds(30));
        } catch (DataAccessException e) {
            log.warn("Не удалось записать список в кэш");
        }
        return ResponseEntity.ok().header("X-Cache", "MISS").body(list);
    }

    @GetMapping("/{id}")
    public Talk one(@PathVariable long id) {
        return db.query("SELECT * FROM talks WHERE id = ?", ROW, id).stream()
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody Input in) {
        if (!client.hasSpeaker(in.speakerId())) return unknownSpeaker(in.speakerId());
        Talk talk = db.queryForObject("""
            INSERT INTO talks(speaker_id, title, section, minutes, approved)
            VALUES (?, ?, ?, ?, ?) RETURNING *
            """, ROW, in.speakerId(), in.title().strip(), in.section().strip(), in.minutes(), in.approved());
        invalidate();
        client.send("Доклад #" + talk.id() + ": " + talk.title() + " (спикер " + talk.speakerId() + ")");
        return ResponseEntity.status(HttpStatus.CREATED).body(talk);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable long id, @Valid @RequestBody Input in) {
        if (!client.hasSpeaker(in.speakerId())) return unknownSpeaker(in.speakerId());
        var changed = db.query("""
            UPDATE talks SET speaker_id = ?, title = ?, section = ?, minutes = ?, approved = ?
            WHERE id = ? RETURNING *
            """, ROW, in.speakerId(), in.title().strip(), in.section().strip(), in.minutes(), in.approved(), id);
        if (changed.isEmpty()) return ResponseEntity.notFound().build();
        invalidate();
        return ResponseEntity.ok(changed.getFirst());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (db.update("DELETE FROM talks WHERE id = ?", id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        invalidate();
        client.send("Удалён доклад #" + id);
    }

    private void invalidate() {
        try {
            redis.delete(KEY);
        } catch (DataAccessException e) {
            log.warn("Не удалось сбросить кэш. Время жизни ключа 30 секунд");
        }
    }

    private ResponseEntity<?> unknownSpeaker(long id) {
        return ResponseEntity.badRequest().body(Map.of("error", "Спикер не найден: " + id));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> conflict() {
        return Map.of("error", "Проверьте, остался ли спикер в справочнике");
    }
}
