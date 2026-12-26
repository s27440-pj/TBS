package pl.uszakowo.rabbits_sec;


import jakarta.servlet.http.HttpSession;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")

@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
public class ApiController {

    private final JdbcTemplate jdbc;

    public ApiController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // ================= 1. LOGOWANIE =================
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body, HttpSession session) {
        String username = body.get("username");
        String password = body.get("password");

        List<Map<String, @Nullable Object>> users = jdbc.queryForList(
                "SELECT id, username, role FROM users WHERE username = ? AND password = ?",
                username, password
        );

        if (users.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Błędny login lub hasło"));
        }

        Map<String, Object> user = users.get(0);
        // Zapisujemy tożsamość i rolę w sesji po stronie serwera
        session.setAttribute("userId", user.get("ID") != null ? user.get("ID") : user.get("id"));
        session.setAttribute("role", user.get("ROLE") != null ? user.get("ROLE") : user.get("role"));

        return ResponseEntity.ok(users.get(0));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("status", "Wylogowano"));
    }

    // ================= 2. KRÓLIKI (SQLi + Broken Access Control) =================

    @GetMapping("/rabbits")
    public ResponseEntity<?> getRabbits(@RequestParam(defaultValue = "") String search, HttpSession session) {
        if (session.getAttribute("userId") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        }
        String sql = "SELECT * FROM rabbits WHERE name LIKE ?";
        return ResponseEntity.ok(jdbc.queryForList(sql, "%" + search + "%"));
    }

    // PODATNOŚĆ: Brak walidacji danych wejściowych (puste pola, za długie teksty)
    @PostMapping("/rabbits")
    public ResponseEntity<?> addRabbit(@RequestBody Map<String, String> body, HttpSession session) {
        String role = (String) session.getAttribute("role");

        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        }

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Brak uprawnień (wymagana rola ADMIN)"));
        }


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

    @PutMapping("/rabbits/{id}")
    public ResponseEntity<?> updateRabbit(@PathVariable int id, @RequestBody Map<String, String> body, HttpSession session) {
        String role = (String) session.getAttribute("role");

        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        }

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Brak uprawnień (wymagana rola ADMIN)"));
        }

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

    @DeleteMapping("/rabbits/{id}")
    public ResponseEntity<?> deleteRabbit(@PathVariable int id, HttpSession session) {
        String role = (String) session.getAttribute("role");

        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        }

        if (!"ADMIN".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Brak uprawnień (wymagana rola ADMIN)"));
        }

        jdbc.update("DELETE FROM rabbits WHERE id = ?", id);
        return ResponseEntity.ok(Map.of("status", "Usunięto królika"));
    }

    // ================= 3. SUGESTIE (IDOR + Brak kontroli roli + Stored XSS) =================

    @GetMapping("/suggestions")
    public ResponseEntity<?> getSuggestions(HttpSession session) {
        if (session.getAttribute("userId") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        } else if ("VOLUNTEER".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Nie masz uprawnień do przeglądania sugestii"));
        }

        String sql = """
                SELECT s.id, s.rabbit_id, r.name AS rabbit_name, s.author_id, u.username AS author_name, s.content
                FROM suggestions s
                JOIN rabbits r ON s.rabbit_id = r.id
                JOIN users u ON s.author_id = u.id
                """;
        return ResponseEntity.ok(jdbc.queryForList(sql));
    }

    @PostMapping("/suggestions")
    public ResponseEntity<?> addSuggestion(@RequestBody Map<String, Object> body, HttpSession session) {
        if (session.getAttribute("userId") == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Musisz być zalogowany"));
        } else if ("VOLUNTEER".equals(session.getAttribute("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Nie masz uprawnień do wysyłania sugestii"));
        }

        Object authorId = session.getAttribute("userId");

        String rawContent = body.get("content") != null ? body.get("content").toString() : "";
        String cleanContent = Jsoup.clean(rawContent, Safelist.none());
        jdbc.update(
                "INSERT INTO suggestions (rabbit_id, author_id, content) VALUES (?, ?, ?)",
                body.get("rabbitId"), authorId, cleanContent
        );
        return ResponseEntity.ok(Map.of("status", "Dodano sugestię"));
    }
}
