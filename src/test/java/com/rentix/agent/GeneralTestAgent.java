package com.rentix.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:rentix_agent;DB_CLOSE_DELAY=-1"
)
class GeneralTestAgent {

    private static final Set<String> ROLES = Set.of("ANONIM", "MUSTERI", "PERSONEL", "ADMIN");
    private static final Set<String> GET_PATHS = Set.of("/", "/araclar", "/login", "/register", "/panel", "/profil",
            "/admin", "/admin/users", "/admin/cars", "/admin/rapor", "/personel", "/musteri", "/rezervasyon/listem");
    private static final Set<String> POST_PATHS = Set.of("/register", "/rezervasyon");
    private static final Set<Integer> STATUSES = Set.of(200, 403, 404);
    private static final Pattern TEST_METHOD =
            Pattern.compile("@(?:Test|ParameterizedTest)\\b[\\s\\S]*?\\bvoid\\s+(\\w+)\\s*\\(");

    @LocalServerPort
    private int port;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void generalAgentFindsAndRunsMissingScenarios() throws Exception {
        String model = System.getProperty("ollama.model", "qwen2.5:3b");
        String ollamaUrl = System.getProperty("ollama.url", "http://localhost:11434");
        LocalDate today = LocalDate.now();

        AgentLog log = new AgentLog(Path.of("target", "ai-agent"));
        OllamaClient llm = new OllamaClient(ollamaUrl, model, log);

        String requirements = Files.readString(Path.of("docs", "requirements.md"));
        List<String> existingTests = collectExistingTests(Path.of("src", "test", "java"));
        System.out.println("[AI-AGENT] Mevcut test sayısı: " + existingTests.size());

        List<AgentScenario> scenarios = new ArrayList<>();
        List<String> rejected = new ArrayList<>();

        try {
            for (int attempt = 1; attempt <= 3 && scenarios.size() < 3; attempt++) {
                scenarios.clear();
                rejected.clear();
                String answer = llm.generate("Senaryo üretimi (deneme " + attempt + ")",
                        scenarioPrompt(requirements, existingTests, today), true);
                parseScenarios(answer, requirements, scenarios, rejected);
                System.out.println("[AI-AGENT] Deneme " + attempt + ": " + scenarios.size()
                        + " geçerli, " + rejected.size() + " elenen senaryo");
            }

            assertTrue(scenarios.size() >= 3,
                    "LLM yeterli sayıda geçerli senaryo üretmedi. Ayrıntılar: target/ai-agent/llm-log.md");

            ScenarioRunner runner = new ScenarioRunner("http://127.0.0.1:" + port, today);
            for (AgentScenario scenario : scenarios) {
                runner.run(scenario);
                System.out.println("[AI-AGENT] " + (scenario.passed ? "GEÇTİ " : "KALDI ")
                        + scenario.id + " - " + scenario.title);
                if (!scenario.passed) {
                    scenario.analysis = llm.generate("Hata analizi: " + scenario.id,
                            analysisPrompt(requirements, scenario), false);
                }
            }

            String summary = llm.generate("Sonuç özeti", summaryPrompt(scenarios), false);
            log.write("report.md", buildReport(model, today, existingTests.size(), scenarios, rejected, summary));
        } finally {
            log.writeLlmLog();
        }

        long failed = scenarios.stream().filter(s -> !s.passed).count();
        System.out.println("[AI-AGENT] Toplam: " + scenarios.size() + ", geçen: "
                + (scenarios.size() - failed) + ", kalan: " + failed);
        System.out.println("[AI-AGENT] Rapor: target/ai-agent/report.md");
        assertEquals(0, failed, "AI test ajanı " + failed + " başarısız senaryo buldu. Rapor: target/ai-agent/report.md");
    }

    private List<String> collectExistingTests(Path root) throws IOException {
        List<String> names = new ArrayList<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).sorted().toList()) {
                if (file.toString().contains("/agent/")) {
                    continue;
                }
                String className = file.getFileName().toString().replace(".java", "");
                Matcher matcher = TEST_METHOD.matcher(Files.readString(file));
                while (matcher.find()) {
                    names.add(className + "." + matcher.group(1));
                }
            }
        }
        return names;
    }

    private String scenarioPrompt(String requirements, List<String> existingTests, LocalDate today) {
        return """
                Sen bir yazılım test uzmanısın. Görevin, gereksinimleri aşağıda verilen "Rentix" araç kiralama \
                web uygulaması için MEVCUT TESTLERİN KAPSAMADIĞI durumları bulmak ve bunlar için yeni test senaryoları üretmek.

                Bugünün tarihi: %s

                === GEREKSİNİMLER ===
                %s

                === MEVCUT TESTLER (%d adet) ===
                %s

                === GÖREV ===
                Mevcut testlerde olmayan 8 yeni test senaryosu üret. Senaryoların dağılımı şöyle olsun:
                - 2 senaryo: POST /register ile kayıt kuralları (yaş, ehliyet, şifre, kullanıcı adı sınır değerleri).
                - 2 senaryo: POST /rezervasyon veya GET /araclar/{id} ile rezervasyon ve fiyat kuralları (gün sayısı, tarih, bakımdaki araç).
                - 1 senaryo: GET /araclar filtreleri (fiyat aralığı, kategori).
                - 3 senaryo: farklı rollerle erişim kontrolü.

                Kurallar:
                - Sadece gereksinimlerde geçen adresleri kullan.
                - role: ANONIM, MUSTERI, PERSONEL veya ADMIN olmalı.
                - method: GET veya POST olmalı. POST sadece /register ve /rezervasyon için kullanılabilir.
                - Araç detayı için path "/araclar/3" gibi olmalı.
                - Tarih parametrelerine gerçek tarih yazma. TODAY, TODAY+5, TODAY-2 gibi ifadeler kullan.
                - expectedStatus: 200, 403 veya 404 olmalı.
                - ANONIM kullanıcı korumalı bir sayfaya girerse 403 almaz, giriş sayfasına yönlendirilir: expectedStatus 200, expectedText "Giriş Yap".
                - Giriş yapmış ama yetkisi olmayan kullanıcı için: expectedStatus 403, expectedText "Bu sayfaya erişim yetkiniz yok.".
                - Form hatalarında sayfa 200 döner ve hata mesajı gösterilir.
                - expectedText: "Sayfa mesajları" listesindeki metinlerden biri ya da boş ("") olmalı.
                - reason: Bu senaryonun mevcut testlerde neden olmadığını kısaca açıkla.
                - Cevabın SADECE aşağıdaki biçimde JSON olsun, başka bir şey yazma.

                {"scenarios":[{"id":"S1","title":"Müşteri admin raporunu açamaz","reason":"Mevcut testler müşterinin rapor sayfasına erişimini denemiyor","role":"MUSTERI","method":"GET","path":"/admin/rapor","params":{},"expectedStatus":403,"expectedText":"Bu sayfaya erişim yetkiniz yok."}]}
                """.formatted(today, requirements, existingTests.size(), String.join("\n", existingTests));
    }

    private String analysisPrompt(String requirements, AgentScenario scenario) {
        String page = scenario.pageText.length() > 1500 ? scenario.pageText.substring(0, 1500) : scenario.pageText;
        return """
                Rentix araç kiralama uygulamasında bir test senaryosu başarısız oldu. Gereksinimlere bakarak olası \
                nedeni 2-3 cümleyle Türkçe açıkla. Son satıra "SONUÇ: GERÇEK HATA" ya da \
                "SONUÇ: BEKLENTİ YANLIŞ OLABİLİR" yaz.

                Senaryo: %s
                Rol: %s
                İstek: %s
                Beklenen: %s
                Gerçekleşen: %s
                Sayfa içeriği (kısaltılmış): %s

                === GEREKSİNİMLER ===
                %s
                """.formatted(scenario.title, scenario.role, scenario.request(), scenario.expected(),
                scenario.actual(), page, requirements);
    }

    private String summaryPrompt(List<AgentScenario> scenarios) {
        StringBuilder lines = new StringBuilder();
        for (AgentScenario s : scenarios) {
            lines.append("- ").append(s.passed ? "GEÇTİ" : "KALDI").append(": ").append(s.title)
                    .append(" (").append(s.role).append(", ").append(s.request()).append(")\n");
        }
        return """
                Aşağıda Rentix araç kiralama uygulaması için bir AI test ajanının ürettiği ve çalıştırdığı \
                test senaryolarının sonuçları var. Sonuçları 4-5 cümleyle Türkçe özetle. Hangi alanların \
                test edildiğini, bulunan sorunları ve uygulama için önerini yaz.

                %s
                """.formatted(lines);
    }

    private void parseScenarios(String answer, String requirements, List<AgentScenario> scenarios, List<String> rejected) {
        JsonNode root;
        try {
            root = mapper.readTree(answer);
        } catch (Exception e) {
            rejected.add("Yanıt JSON olarak okunamadı: " + e.getMessage());
            return;
        }

        int index = 0;
        for (JsonNode node : root.path("scenarios")) {
            index++;
            AgentScenario s = new AgentScenario();
            s.id = node.path("id").asText("S" + index);
            s.title = node.path("title").asText("");
            s.reason = node.path("reason").asText("");
            s.role = node.path("role").asText("").toUpperCase(Locale.ROOT);
            s.method = node.path("method").asText("GET").toUpperCase(Locale.ROOT);
            s.path = node.path("path").asText("");
            for (Map.Entry<String, JsonNode> entry : node.path("params").properties()) {
                s.params.put(entry.getKey(), entry.getValue().asText());
            }
            s.expectedStatus = node.path("expectedStatus").asInt(0);
            s.expectedText = node.path("expectedText").asText("");

            moveQueryToParams(s);

            if (!s.expectedText.isBlank() && !requirements.contains(s.expectedText)) {
                s.note = "Beklenen metin gereksinimlerde yok, sadece durum kodu kontrol edildi: \"" + s.expectedText + "\"";
                s.expectedText = "";
            }

            String problem = validate(s);
            if (problem == null) {
                scenarios.add(s);
            } else {
                rejected.add(s.id + " (" + s.title + "): " + problem);
            }
        }
    }

    private void moveQueryToParams(AgentScenario s) {
        int index = s.path.indexOf('?');
        if (index < 0) {
            return;
        }
        String query = s.path.substring(index + 1);
        s.path = s.path.substring(0, index);
        for (String pair : query.split("&")) {
            String[] parts = pair.split("=", 2);
            if (parts.length == 2) {
                s.params.put(parts[0], parts[1]);
            }
        }
    }

    private String validate(AgentScenario s) {
        if (!ROLES.contains(s.role)) {
            return "geçersiz rol: " + s.role;
        }
        if (!STATUSES.contains(s.expectedStatus)) {
            return "geçersiz beklenen durum kodu: " + s.expectedStatus;
        }
        if (s.method.equals("GET")) {
            if (!GET_PATHS.contains(s.path) && !s.path.matches("/araclar/\\d+")) {
                return "izin verilmeyen adres: " + s.path;
            }
        } else if (s.method.equals("POST")) {
            if (!POST_PATHS.contains(s.path)) {
                return "izin verilmeyen POST adresi: " + s.path;
            }
        } else {
            return "geçersiz HTTP metodu: " + s.method;
        }
        return null;
    }

    private String buildReport(String model, LocalDate today, int existingTestCount, List<AgentScenario> scenarios,
                               List<String> rejected, String summary) {
        long passed = scenarios.stream().filter(s -> s.passed).count();
        StringBuilder r = new StringBuilder();

        r.append("# AI Test Ajanı Raporu\n\n");
        r.append("- Tarih: ").append(today).append("\n");
        r.append("- Model: ").append(model).append(" (Ollama, yerel)\n");
        r.append("- İncelenen mevcut test sayısı: ").append(existingTestCount).append("\n");
        r.append("- Üretilen geçerli senaryo: ").append(scenarios.size()).append("\n");
        r.append("- Elenen senaryo: ").append(rejected.size()).append("\n");
        r.append("- Sonuç: ").append(passed).append(" geçti, ").append(scenarios.size() - passed).append(" kaldı\n\n");

        r.append("## Senaryolar\n\n");
        r.append("| # | Senaryo | Rol | İstek | Beklenen | Gerçekleşen | Sonuç |\n");
        r.append("|---|---|---|---|---|---|---|\n");
        for (AgentScenario s : scenarios) {
            r.append("| ").append(s.id)
                    .append(" | ").append(cell(s.title))
                    .append(" | ").append(s.role)
                    .append(" | ").append(cell(s.request()))
                    .append(" | ").append(cell(s.expected()))
                    .append(" | ").append(cell(s.actual()))
                    .append(" | ").append(s.passed ? "✅" : "❌")
                    .append(" |\n");
        }

        r.append("\n## Senaryo Gerekçeleri\n\n");
        for (AgentScenario s : scenarios) {
            r.append("- **").append(s.id).append("** ").append(s.reason).append("\n");
            if (!s.note.isBlank()) {
                r.append("  - Not: ").append(s.note).append("\n");
            }
        }

        if (scenarios.stream().anyMatch(s -> !s.passed)) {
            r.append("\n## Hata Analizleri\n\n");
            for (AgentScenario s : scenarios) {
                if (!s.passed) {
                    r.append("### ").append(s.id).append(" - ").append(s.title).append("\n\n");
                    r.append(s.analysis).append("\n\n");
                }
            }
        }

        if (!rejected.isEmpty()) {
            r.append("\n## Elenen Senaryolar\n\n");
            for (String reason : rejected) {
                r.append("- ").append(reason).append("\n");
            }
        }

        r.append("\n## LLM Özeti\n\n").append(summary).append("\n\n");
        r.append("Bütün promptlar ve LLM yanıtları: `llm-log.md`\n");
        return r.toString();
    }

    private String cell(String text) {
        return text.replace("|", "\\|").replace("\n", " ");
    }
}