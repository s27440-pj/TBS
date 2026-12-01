package pl.uszakowo.rabbits_sec;


import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
// Podatność konfiguracyjna: otwarty CORS dla każdej domeny
@CrossOrigin(origins = "*")
public class ApiController {

    private final JdbcTemplate jdbc;

    public ApiController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ================= 1. LOGOWANIE =================
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        List users = jdbc.queryForList(
                "SELECT id, username, role FROM users WHERE username = ? AND password = ?",
                username, password
        );

        if (users.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Błędny login lub hasło"));
        }
        return ResponseEntity.ok(users.get(0));
    }

    // ================= 2. KRÓLIKI (SQLi + Broken Access Control) =================

    @GetMapping("/rabbits")
    public List getRabbits(@RequestParam(defaultValue = "") String search) {
        String sql = "SELECT * FROM rabbits WHERE name LIKE ?";
        return jdbc.queryForList(sql, "%" + search + "%");
    }

    // PODATNOŚĆ: Brak sprawdzenia roli na backendzie (pracownik i wolontariusz też mogą dodać)
    // PODATNOŚĆ: Brak walidacji danych wejściowych (puste pola, za długie teksty)
    // PODATNOŚĆ: XSS
    @PostMapping("/rabbits")
    public ResponseEntity<?> addRabbit(@RequestBody Map<String, String> body) {
        String rawName = body.get("name") != null ? body.get("name") : "";
        String cleanName = Jsoup.clean(rawName, Safelist.none());
        String rawBreed = body.get("breed") != null ? body.get("breed") : "";
        String cleanBreed = Jsoup.clean(rawBreed, Safelist.none());
        String rawNotes = body.get("health_notes") != null ? body.get("health_notes") : "";
        String cleanNotes = Jsoup.clean(rawNotes, Safelist.none());
        jdbc.update(
                "INSERT INTO rabbits (name, breed, health_notes) VALUES (?, ?, ?)",
                cleanName, cleanBreed, cleanNotes
        );
        return ResponseEntity.ok(Map.of("status", "Dodano królika"));
    }

    // PODATNOŚĆ: Brak sprawdzenia roli ADMIN przy edycji
    // PODATNOŚĆ: XSS
    @PutMapping("/rabbits/{id}")
    public ResponseEntity<?> updateRabbit(@PathVariable int id, @RequestBody Map<String, String> body) {
        String rawName = body.get("name") != null ? body.get("name") : "";
        String cleanName = Jsoup.clean(rawName, Safelist.none());
        String rawBreed = body.get("breed") != null ? body.get("breed") : "";
        String cleanBreed = Jsoup.clean(rawBreed, Safelist.none());
        String rawNotes = body.get("health_notes") != null ? body.get("health_notes") : "";
        String cleanNotes = Jsoup.clean(rawNotes, Safelist.none());
        jdbc.update(
                "UPDATE rabbits SET name = ?, breed = ?, health_notes = ? WHERE id = ?",
                cleanName, cleanBreed, cleanNotes, id
        );
        return ResponseEntity.ok(Map.of("status", "Zaktualizowano królika"));
    }

    // PODATNOŚĆ: Brak sprawdzenia roli ADMIN przy usuwaniu
    @DeleteMapping("/rabbits/{id}")
    public ResponseEntity<?> deleteRabbit(@PathVariable int id) {
        jdbc.update("DELETE FROM rabbits WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("status", "Usunięto królika"));
    }

    // ================= 3. SUGESTIE (IDOR + Brak kontroli roli + Stored XSS) =================

    @GetMapping("/suggestions")
    public List getSuggestions() {
        String sql = """
                SELECT s.id, s.rabbit_id, r.name AS rabbit_name, s.author_id, u.username AS author_name, s.content
                FROM suggestions s
                JOIN rabbits r ON s.rabbit_id = r.id
                JOIN users u ON s.author_id = u.id
                """;
        return jdbc.queryForList(sql);
    }

    // PODATNOŚĆ 1 (IDOR): authorId jest brany z JSON-a od klienta (pracownik1 może wpisać authorId=3 czyli pracownik2)
    // PODATNOŚĆ 2 (Kontrola dostępu): brak weryfikacji czy dzwoni EMPLOYEE (wolontariusz też może wysłać)
    @PostMapping("/suggestions")
    public ResponseEntity<?> addSuggestion(@RequestBody Map<String, Object> body) {
        String rawContent = body.get("content") != null ? body.get("content").toString() : "";
        String cleanContent = Jsoup.clean(rawContent, Safelist.none());
        jdbc.update(
                "INSERT INTO suggestions (rabbit_id, author_id, content) VALUES (?, ?, ?)",
                body.get("rabbitId"), body.get("authorId"), cleanContent
        );
        return ResponseEntity.ok(Map.of("status", "Dodano sugestię"));
    }
}
