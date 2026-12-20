package ru.ithub.app;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/speakers")
public class SpeakerController {
    record Input(@NotBlank @Size(max = 120) String fullName,
                 @NotBlank @Size(max = 32) String phone) {}
    record Speaker(long id, String fullName, String phone) {}

    private static final RowMapper<Speaker> ROW = (rs, i) ->
        new Speaker(rs.getLong("id"), rs.getString("full_name"), rs.getString("phone"));
    private final JdbcTemplate db;

    public SpeakerController(JdbcTemplate db) {
        this.db = db;
    }

    @GetMapping
    public List<Speaker> all() {
        return db.query("SELECT * FROM speakers ORDER BY id", ROW);
    }

    @GetMapping("/{id}")
    public Speaker one(@PathVariable long id) {
        return db.query("SELECT * FROM speakers WHERE id = ?", ROW, id).stream()
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Speaker create(@Valid @RequestBody Input input) {
        return db.queryForObject("INSERT INTO speakers(full_name, phone) VALUES (?, ?) RETURNING *",
            ROW, input.fullName().strip(), input.phone().strip());
    }

    @PutMapping("/{id}")
    public Speaker update(@PathVariable long id, @Valid @RequestBody Input input) {
        return db.query("UPDATE speakers SET full_name = ?, phone = ? WHERE id = ? RETURNING *",
            ROW, input.fullName().strip(), input.phone().strip(), id).stream()
            .findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        if (db.update("DELETE FROM speakers WHERE id = ?", id) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> linkedTalks() {
        return Map.of("error", "Сначала удалите доклады спикера или смените автора");
    }
}
