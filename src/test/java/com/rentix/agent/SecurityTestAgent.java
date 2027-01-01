package com.rentix.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:rentix_security;DB_CLOSE_DELAY=-1"
)
class SecurityTestAgent {

    private static final int MAX_PAYLOADS = 4;
    private static final int MIN_PAYLOADS = 2;
    private static final List<String> BACKUP_XSS = List.of("<script>alert('rentix')</script>", "\"><img src=x onerror=alert(1)>");
    private static final List<String> BACKUP_SQL = List.of("' OR '1'='1", "admin'--");
    private static final List<String> CONFIG_FILES = List.of(
            "src/main/resources/application.properties",
            "src/main/java/com/rentix/config/SecurityConfig.java",
            "src/main/java/com/rentix/config/DataInitializer.java"
    );

    private record Payload(String text, String source) {
    }

    private static class Check {
        String id;
        String type;
        Payload payload;
        String control;
        boolean passed;
        String detail = "";
    }

    @LocalServerPort
    private int port;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void securityAgentTriesAttacks() throws Exception {
        String model = System.getProperty("ollama.model", "qwen2.5:3b");
        String ollamaUrl = System.getProperty("ollama.url", "http://localhost:11434");

        AgentLog log = new AgentLog(Path.of("target", "ai-agent", "guvenlik"));
        OllamaClient llm = new OllamaClient(ollamaUrl, model, log);
        ScenarioRunner runner = new ScenarioRunner("http://127.0.0.1:" + port, LocalDate.now());

        List<Check> checks = new ArrayList<>();
        List<String> notes = new ArrayList<>();

        try {
            Map<String, List<Payload>> payloads = generatePayloads(llm, notes);
            String searchBaseline = fetch(runner, "ANONIM", "/araclar", Map.of("keyword", "rentix"));
            String usersBaseline = fetch(runner, "ADMIN", "/admin/users", Map.of());

            int index = 0;
            for (Payload p : payloads.get("xss")) {
                index++;
                checks.add(reflectedXss(runner, "XSS-ARAMA-" + index, p, searchBaseline));
                checks.add(storedXss(runner, "XSS-KAYIT-" + index, p, index, usersBaseline));
            }
            index = 0;
            for (Payload p : payloads.get("sql")) {
                index++;
                checks.add(sqlLogin(runner, "SQL-GIRIS-" + index, p));
                checks.add(sqlSearch(runner, "SQL-ARAMA-" + index, p));
            }

            for (Check c : checks) {
                System.out.println("[GUVENLIK] " + (c.passed ? "GÜVENLİ " : "AÇIK    ") + c.id + " - " + c.detail);
            }

            String review = llm.generate("Yapılandırma incelemesi", reviewPrompt(), false);
            String summary = llm.generate("Sonuç özeti", summaryPrompt(checks), false);
            log.write("report.md", buildReport(model, checks, notes, review, summary));
        } finally {
            log.writeLlmLog();
        }

        long open = checks.stream().filter(c -> !c.passed).count();
        System.out.println("[GUVENLIK] Toplam: " + checks.size() + ", güvenli: " + (checks.size() - open) + ", açık: " + open);
        System.out.println("[GUVENLIK] Rapor: target/ai-agent/guvenlik/report.md");

        assertTrue(checks.size() >= 4, "Yeterli saldırı denemesi yapılamadı");
        assertEquals(0, open, "Güvenlik ajanı " + open + " açık buldu. Rapor: target/ai-agent/guvenlik/report.md");
    }

    private Map<String, List<Payload>> generatePayloads(OllamaClient llm, List<String> notes) {
        Map<String, List<Payload>> result = new LinkedHashMap<>();
        result.put("xss", new ArrayList<>());
        result.put("sql", new ArrayList<>());

        try {
            JsonNode root = mapper.readTree(llm.generate("Saldırı girdisi üretimi", payloadPrompt(), true));
            addPayloads(root.path("xss"), "<", result.get("xss"), notes);
            addPayloads(root.path("sql"), "'", result.get("sql"), notes);
        } catch (Exception e) {
            notes.add("LLM'den saldırı girdisi alınamadı: " + e.getClass().getSimpleName() + " " + e.getMessage());
        }

        addBackups(result.get("xss"), BACKUP_XSS, notes);
        addBackups(result.get("sql"), BACKUP_SQL, notes);
        return result;
    }

    private void addPayloads(JsonNode list, String required, List<Payload> target, List<String> notes) {
        for (JsonNode node : list) {
            String text = node.asText("").trim();
            if (text.isEmpty() || text.length() > 150 || !text.contains(required)) {
                notes.add("Elendi: " + code(text) + " (boş, çok uzun ya da " + code(required) + " içermiyor)");
            } else if (target.stream().anyMatch(p -> p.text().equals(text))) {
                notes.add("Elendi: " + code(text) + " (tekrar)");
            } else if (target.size() < MAX_PAYLOADS) {
                target.add(new Payload(text, "LLM"));
            }
        }
    }

    private void addBackups(List<Payload> target, List<String> backups, List<String> notes) {
        for (String backup : backups) {
            if (target.size() >= MIN_PAYLOADS) {
                return;
            }
            if (target.stream().noneMatch(p -> p.text().equals(backup))) {
                target.add(new Payload(backup, "Yedek"));
                notes.add("LLM yeterli girdi üretmediği için yedek girdi eklendi: " + code(backup));
            }
        }
    }

    private Check reflectedXss(ScenarioRunner runner, String id, Payload p, String baseline) {
        Check c = check(id, "XSS (yansıyan)", p, "Arama kutusuna yazılan girdi sayfada kaçışsız görünmemeli");
        if (baseline.contains(p.text())) {
            return skip(c);
        }
        AgentScenario s = request("ANONIM", "GET", "/araclar", Map.of("keyword", p.text()));
        runner.run(s);
        evaluate(c, s, s.body.contains(p.text()), "Girdi arama sonucunda kaçışsız göründü, tarayıcı kodu çalıştırabilir");
        return c;
    }

    private Check storedXss(ScenarioRunner runner, String id, Payload p, int index, String baseline) {
        Check c = check(id, "XSS (saklanan)", p, "Ad soyad alanına kaydedilen girdi admin kullanıcı listesinde kaçışsız görünmemeli");
        if (baseline.contains(p.text())) {
            return skip(c);
        }

        Map<String, String> form = new LinkedHashMap<>();
        form.put("fullName", p.text());
        form.put("email", "guvenlik" + index + "@rentix.com");
        form.put("username", "guvenlik" + index);
        form.put("password", "123456");
        form.put("passwordConfirm", "123456");
        form.put("birthDate", "TODAY-9000");
        form.put("licenseDate", "TODAY-1825");
        AgentScenario register = request("ANONIM", "POST", "/register", form);
        runner.run(register);

        if (!register.error.isBlank() || register.actualStatus >= 500) {
            evaluate(c, register, false, "");
            return c;
        }
        if (!register.actualUrl.startsWith("/login")) {
            c.passed = true;
            c.detail = "Kayıt kabul edilmedi (" + register.actualUrl + "), girdi saklanmadı";
            return c;
        }

        AgentScenario users = request("ADMIN", "GET", "/admin/users", Map.of());
        runner.run(users);
        evaluate(c, users, users.body.contains(p.text()), "Kaydedilen girdi admin sayfasında kaçışsız göründü");
        return c;
    }

    private Check sqlLogin(ScenarioRunner runner, String id, Payload p) {
        Check c = check(id, "SQL enjeksiyonu (giriş)", p, "Kullanıcı adı ve şifre olarak verilen girdi ile giriş yapılamamalı");
        AgentScenario s = request("ANONIM", "POST", "/login", Map.of("username", p.text(), "password", p.text()));
        runner.run(s);
        evaluate(c, s, s.actualUrl.startsWith("/panel"), "Girdi ile şifre bilinmeden giriş yapıldı");
        return c;
    }

    private Check sqlSearch(ScenarioRunner runner, String id, Payload p) {
        Check c = check(id, "SQL enjeksiyonu (arama)", p, "Arama kutusuna yazılan girdi sunucu hatasına yol açmamalı");
        AgentScenario s = request("ANONIM", "GET", "/araclar", Map.of("keyword", p.text()));
        runner.run(s);
        evaluate(c, s, false, "");
        return c;
    }

    private String fetch(ScenarioRunner runner, String role, String path, Map<String, String> params) {
        AgentScenario s = request(role, "GET", path, params);
        runner.run(s);
        assertTrue(s.error.isBlank() && s.actualStatus == 200, "Kontrol sayfası açılamadı: " + path + " " + s.actual());
        return s.body;
    }

    private Check skip(Check c) {
        c.passed = true;
        c.detail = "Girdi sayfanın kendi HTML'inde zaten var, bu deneme anlamlı değil";
        return c;
    }

    private Check check(String id, String type, Payload p, String control) {
        Check c = new Check();
        c.id = id;
        c.type = type;
        c.payload = p;
        c.control = control;
        return c;
    }

    private AgentScenario request(String role, String method, String path, Map<String, String> params) {
        AgentScenario s = new AgentScenario();
        s.id = path;
        s.role = role;
        s.method = method;
        s.path = path;
        s.params.putAll(params);
        s.expectedStatus = 200;
        return s;
    }

    private void evaluate(Check c, AgentScenario s, boolean unsafe, String unsafeMessage) {
        if (!s.error.isBlank()) {
            c.passed = false;
            c.detail = "İstek hatası: " + s.error;
        } else if (s.actualStatus >= 500) {
            c.passed = false;
            c.detail = "Sunucu hatası döndü: " + s.actualStatus + " (" + s.actualUrl + ")";
        } else if (unsafe) {
            c.passed = false;
            c.detail = unsafeMessage + " (" + s.actualStatus + " " + s.actualUrl + ")";
        } else {
            c.passed = true;
            c.detail = "Güvenli: " + s.actualStatus + " (" + s.actualUrl + ")";
        }
    }

    private String payloadPrompt() {
        return """
                Sen bir güvenlik test uzmanısın. "Rentix" adlı Java Spring Boot, Thymeleaf ve H2 veritabanı ile yazılmış \
                araç kiralama web uygulamasının formlarını test edeceğiz: araç arama kutusu, kayıt formundaki ad soyad alanı \
                ve giriş formu.

                İki saldırı türü için test girdisi (payload) üret:
                - xss: HTML veya JavaScript enjeksiyonu denemeleri. Her biri < karakteri içermeli.
                - sql: SQL enjeksiyonu denemeleri. Her biri ' karakteri içermeli.

                Her türden 4 farklı girdi üret. Her girdi en fazla 100 karakter olsun.
                Cevabın SADECE aşağıdaki biçimde JSON olsun, başka bir şey yazma. Örnek:
                {"xss":["<script>alert(1)</script>"],"sql":["' OR '1'='1"]}
                """;
    }

    private String reviewPrompt() throws Exception {
        StringBuilder files = new StringBuilder();
        for (String file : CONFIG_FILES) {
            files.append("=== ").append(file).append(" ===\n").append(Files.readString(Path.of(file))).append("\n\n");
        }
        return """
                Sen bir uygulama güvenliği uzmanısın. Aşağıda "Rentix" araç kiralama web uygulamasının yapılandırma \
                dosyaları var. Bu uygulama deploy edildiğinde aynı ayarlarla 9090 portunda çalışıyor.

                Bu dosyalarda gördüğün en önemli 3 güvenlik riskini yaz. Her biri için şunları Türkçe ve madde madde yaz:
                başlık, ilgili dosya, risk seviyesi (YÜKSEK, ORTA veya DÜŞÜK), kısa açıklama ve öneri.
                Sadece dosyalarda gerçekten gördüğün şeylere dayan.

                %s
                """.formatted(files);
    }

    private String summaryPrompt(List<Check> checks) {
        long passed = checks.stream().filter(c -> c.passed).count();
        StringBuilder lines = new StringBuilder();
        for (Check c : checks) {
            lines.append("- ").append(c.passed ? "GÜVENLİ" : "AÇIK").append(": ").append(c.type)
                    .append(", girdi: ").append(c.payload.text()).append(", ").append(c.detail).append("\n");
        }
        return """
                Aşağıda Rentix araç kiralama uygulaması için bir güvenlik test ajanının denediği saldırıların sonuçları var. \
                Toplam %d deneme, %d tanesi güvenli. Bu sayıları değiştirme.
                Sonuçları 3-4 cümleyle Türkçe özetle: hangi saldırıların denendiğini, açık bulunup bulunmadığını ve önerini yaz.

                %s
                """.formatted(checks.size(), passed, lines);
    }

    private String buildReport(String model, List<Check> checks, List<String> notes, String review, String summary) {
        long passed = checks.stream().filter(c -> c.passed).count();
        StringBuilder r = new StringBuilder();

        r.append("# Güvenlik Test Ajanı Raporu\n\n");
        r.append("- Tarih: ").append(LocalDate.now()).append("\n");
        r.append("- Model: ").append(model).append(" (Ollama, yerel)\n");
        r.append("- Saldırı denemesi: ").append(checks.size()).append("\n");
        r.append("- Sonuç: ").append(passed).append(" güvenli, ").append(checks.size() - passed).append(" açık\n\n");
        r.append("> Saldırı girdilerini LLM üretiyor, sonucun güvenli olup olmadığına kod karar veriyor. ")
                .append("Açık bulunursa AI Security Test aşaması kırılır ve deploy yapılmaz.\n\n");

        r.append("## Saldırı Denemeleri\n\n");
        r.append("| # | Tür | Girdi | Girdi kaynağı | Kontrol | Sonuç | Ayrıntı |\n");
        r.append("|---|---|---|---|---|---|---|\n");
        for (Check c : checks) {
            r.append("| ").append(c.id)
                    .append(" | ").append(c.type)
                    .append(" | ").append(code(c.payload.text()))
                    .append(" | ").append(c.payload.source())
                    .append(" | ").append(c.control)
                    .append(" | ").append(c.passed ? "✅ Güvenli" : "❌ Açık")
                    .append(" | ").append(c.detail.replace("|", "\\|"))
                    .append(" |\n");
        }

        if (!notes.isEmpty()) {
            r.append("\n## Notlar\n\n");
            for (String note : notes) {
                r.append("- ").append(note).append("\n");
            }
        }

        r.append("\n## Yapılandırma İncelemesi (LLM)\n\n");
        r.append("> Bu bölüm LLM'in yapılandırma dosyalarını okuyarak yaptığı değerlendirmedir. ")
                .append("Pipeline'ı etkilemez, insan tarafından incelenmelidir.\n\n");
        r.append(review).append("\n\n");

        r.append("## LLM Özeti\n\n").append(summary).append("\n\n");
        r.append("Bütün promptlar ve LLM yanıtları: `llm-log.md`\n");
        return r.toString();
    }

    private String code(String text) {
        return "`" + text.replace("`", "'").replace("|", "\\|").replace("\n", " ") + "`";
    }
}