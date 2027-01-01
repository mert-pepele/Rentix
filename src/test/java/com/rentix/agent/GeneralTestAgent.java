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
import java.util.HashSet;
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
    private static final Set<Integer> STATUSES = Set.of(200, 403, 404);
    private static final int MAX_ATTEMPTS = 2;
    private static final int PER_AREA = 2;
    private static final String NO_ACCESS = "Bu sayfaya erişim yetkiniz yok.";
    private static final Set<String> LOGGED_IN = Set.of("MUSTERI", "PERSONEL", "ADMIN");
    private static final Map<String, Set<String>> ALLOWED_ROLES = Map.of(
            "/panel", LOGGED_IN,
            "/profil", LOGGED_IN,
            "/admin", Set.of("ADMIN"),
            "/admin/users", Set.of("ADMIN"),
            "/admin/cars", Set.of("ADMIN"),
            "/admin/rapor", Set.of("ADMIN"),
            "/personel", Set.of("ADMIN", "PERSONEL"),
            "/musteri", Set.of("MUSTERI"),
            "/rezervasyon/listem", Set.of("MUSTERI"),
            "/rezervasyon", Set.of("MUSTERI")
    );
    private static final List<Area> AREAS = List.of(
            new Area("KAYIT",
                    "POST /register ile kayıt kurallarını dene: yaş sınırı, ehliyet süresi, şifre uzunluğu, şifre tekrarı, boş alanlar.",
                    Set.of("POST /register"),
                    """
                    {"id":"1","title":"Ehliyeti 1 yıllık olan kullanıcı kayıt olamaz","reason":"Mevcut testler 1 yıllık ehliyetle web formundan kaydı denemiyor","role":"ANONIM","method":"POST","path":"/register","params":{"fullName":"Deneme Kullanici","email":"deneme@rentix.com","username":"deneme1","password":"123456","passwordConfirm":"123456","birthDate":"TODAY-9000","licenseDate":"TODAY-365"},"expectedStatus":200,"expectedText":"Ehliyetiniz en az 2 yıllık olmalı."}"""),
            new Area("REZERVASYON",
                    "GET /araclar/{id} (startDate, endDate, fullInsurance, childSeat) veya MUSTERI rolüyle POST /rezervasyon "
                            + "(carId, startDate, endDate) ile tarih ve fiyat kurallarını dene: gün sayısı sınırları, geçmiş tarih, "
                            + "bitişin başlangıçtan önce olması, bakımdaki araç (id 6).",
                    Set.of("GET /araclar/{id}", "POST /rezervasyon"),
                    """
                    {"id":"1","title":"31 günlük kiralama için fiyat hesaplanmaz","reason":"Mevcut testler 30 gün sınırını araç detay sayfasında denemiyor","role":"MUSTERI","method":"GET","path":"/araclar/2","params":{"startDate":"TODAY+1","endDate":"TODAY+32"},"expectedStatus":200,"expectedText":"En fazla 30 günlük kiralama yapılabilir."}"""),
            new Area("FILTRE",
                    "GET /araclar filtrelerini dene: keyword, category, transmission, fuelType, minPrice, maxPrice, onlyAvailable.",
                    Set.of("GET /araclar"),
                    """
                    {"id":"1","title":"Negatif en düşük fiyat ile arama yapılamaz","reason":"Mevcut testler negatif fiyatı web sayfasında denemiyor","role":"ANONIM","method":"GET","path":"/araclar","params":{"minPrice":"-100"},"expectedStatus":200,"expectedText":"Fiyat negatif olamaz."}"""),
            new Area("ERISIM",
                    "Korumalı sayfalara farklı rollerle girmeyi dene: /panel, /profil, /admin, /admin/users, /admin/cars, "
                            + "/admin/rapor, /personel, /musteri, /rezervasyon/listem. Yetkisi olmayan giriş yapmış kullanıcı 403 alır, "
                            + "ANONIM kullanıcı giriş sayfasına yönlendirilir (200, \"Giriş Yap\").",
                    Set.of("GET /panel", "GET /profil", "GET /admin", "GET /admin/users", "GET /admin/cars",
                            "GET /admin/rapor", "GET /personel", "GET /musteri", "GET /rezervasyon/listem"),
                    """
                    {"id":"1","title":"Müşteri admin raporunu açamaz","reason":"Mevcut testler müşterinin rapor sayfasına erişimini denemiyor","role":"MUSTERI","method":"GET","path":"/admin/rapor","params":{},"expectedStatus":403,"expectedText":"Bu sayfaya erişim yetkiniz yok."}""")
    );
    private static final Pattern TEST_METHOD =
            Pattern.compile("@(?:Test|ParameterizedTest)\\b[\\s\\S]*?\\bvoid\\s+(\\w+)\\s*\\(");

    private record Area(String name, String task, Set<String> paths, String example) {
    }

    @LocalServerPort
    private int port;

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void generalAgentFindsAndRunsMissingScenarios() throws Exception {
        String model = System.getProperty("ollama.model", "qwen2.5:3b");
        String ollamaUrl = System.getProperty("ollama.url", "http://localhost:11434");
        LocalDate today = LocalDate.now();

        Path outputDir = Path.of("target", "ai-agent");
        AgentLog log = new AgentLog(outputDir);
        Files.deleteIfExists(outputDir.resolve("UNSTABLE"));
        OllamaClient llm = new OllamaClient(ollamaUrl, model, log);

        String requirements = Files.readString(Path.of("docs", "requirements.md"));
        List<String> existingTests = collectExistingTests(Path.of("src", "test", "java"));
        System.out.println("[AI-AGENT] Mevcut test sayısı: " + existingTests.size());

        List<String> pageMessages = pageMessages(requirements);
        String commonPrompt = commonPrompt(requirements, existingTests, today);
        List<AgentScenario> scenarios = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        Set<String> seenRequests = new HashSet<>();

        try {
            for (Area area : AREAS) {
                String feedback = "";
                for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                    List<AgentScenario> found = new ArrayList<>();
                    List<String> areaRejected = new ArrayList<>();
                    try {
                        String answer = llm.generate("Senaryo üretimi: " + area.name() + " (deneme " + attempt + ")",
                                commonPrompt + areaPrompt(area, feedback), true);
                        parseScenarios(answer, area, pageMessages, seenRequests, found, areaRejected);
                    } catch (Exception e) {
                        areaRejected.add(area.name() + " deneme " + attempt + " başarısız oldu: "
                                + e.getClass().getSimpleName() + " " + e.getMessage());
                    }

                    for (String reason : areaRejected) {
                        System.out.println("[AI-AGENT]   Elendi: " + reason);
                    }
                    System.out.println("[AI-AGENT] " + area.name() + " (deneme " + attempt + "): "
                            + found.size() + " geçerli, " + areaRejected.size() + " elenen senaryo");

                    scenarios.addAll(found);
                    rejected.addAll(areaRejected);
                    if (!found.isEmpty()) {
                        break;
                    }
                    feedback = feedbackText(areaRejected);
                }
            }

            assertTrue(scenarios.size() >= 3,
                    "LLM yeterli sayıda geçerli senaryo üretmedi. Ayrıntılar: target/ai-agent/llm-log.md");

            ScenarioRunner runner = new ScenarioRunner("http://127.0.0.1:" + port, today);
            for (AgentScenario scenario : scenarios) {
                runner.run(scenario);
                System.out.println("[AI-AGENT] " + scenario.result() + " " + scenario.id + " - " + scenario.title);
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

        long errors = scenarios.stream().filter(s -> !s.passed && s.verified).count();
        long findings = scenarios.stream().filter(s -> !s.passed && !s.verified).count();
        System.out.println("[AI-AGENT] Toplam: " + scenarios.size() + ", geçen: "
                + (scenarios.size() - errors - findings) + ", hata: " + errors + ", bulgu: " + findings);
        System.out.println("[AI-AGENT] Rapor: target/ai-agent/report.md");

        if (findings > 0) {
            log.write("UNSTABLE", findings + " senaryo incelenmeli. Rapor: report.md\n");
            System.out.println("[AI-AGENT] UYARI: LLM beklentisiyle yazılmış " + findings
                    + " senaryo kaldı. Bunlar pipeline'ı durdurmaz, raporda incelenmeli.");
        }
        assertEquals(0, errors, "AI test ajanı erişim kurallarıyla doğrulanmış " + errors
                + " senaryoda hata buldu. Rapor: target/ai-agent/report.md");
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

    private String commonPrompt(String requirements, List<String> existingTests, LocalDate today) {
        return """
                Sen bir yazılım test uzmanısın. "Rentix" araç kiralama web uygulaması için MEVCUT TESTLERİN \
                KAPSAMADIĞI durumları bulup yeni test senaryoları üreteceksin.

                Bugünün tarihi: %s

                === GEREKSİNİMLER ===
                %s

                === MEVCUT TESTLER (%d adet) ===
                %s

                === GENEL KURALLAR ===
                - role: ANONIM, MUSTERI, PERSONEL veya ADMIN olmalı.
                - Tarihlere gerçek tarih yazma. TODAY, TODAY+5, TODAY-2 gibi ifadeler kullan.
                - expectedStatus: 200, 403 veya 404 olmalı.
                - Form ve filtre hatalarında sayfa 200 döner ve hata mesajı gösterilir.
                - expectedText: "Sayfa mesajları" listesindeki metinlerden biri ya da boş ("") olmalı.
                - reason: Bu senaryonun mevcut testlerde neden olmadığını kısaca açıkla.
                - İki senaryo birbirinden farklı durumları denemeli.

                """.formatted(today, requirements, existingTests.size(), String.join("\n", existingTests));
    }

    private String areaPrompt(Area area, String feedback) {
        return """
                === GÖREV: %s ===
                %s
                Sadece şu adresleri kullan: %s
                Bu alan için %d yeni test senaryosu üret.
                %s
                Cevabın SADECE aşağıdaki biçimde JSON olsun, başka bir şey yazma. Örnek:
                {"scenarios":[%s]}
                """.formatted(area.name(), area.task(), area.paths(), PER_AREA, feedback, area.example());
    }

    private String feedbackText(List<String> rejected) {
        StringBuilder text = new StringBuilder("Önceki cevabındaki senaryolar şu nedenlerle elendi, bunları tekrarlama:\n");
        for (String reason : rejected) {
            text.append("- ").append(reason).append("\n");
        }
        return text.toString();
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
        long passed = scenarios.stream().filter(s -> s.passed).count();
        StringBuilder lines = new StringBuilder();
        for (AgentScenario s : scenarios) {
            lines.append("- ").append(s.result()).append(": ").append(s.title)
                    .append(" (").append(s.role).append(", ").append(s.request()).append(")\n");
        }
        return """
                Aşağıda Rentix araç kiralama uygulaması için bir AI test ajanının ürettiği ve çalıştırdığı \
                test senaryolarının sonuçları var. Toplam %d senaryo, %d tanesi geçti. Bu sayıları değiştirme.
                HATA: erişim kurallarıyla doğrulanmış bir beklenti karşılanmadı. \
                BULGU: LLM'in yazdığı bir beklenti karşılanmadı, beklentinin kendisi yanlış olabilir.
                Sonuçları 4-5 cümleyle Türkçe özetle. Hangi alanların test edildiğini, HATA ve BULGU varsa \
                hangileri olduğunu ve uygulama için önerini yaz.

                %s
                """.formatted(scenarios.size(), passed, lines);
    }

    private void parseScenarios(String answer, Area area, List<String> pageMessages, Set<String> seenRequests,
                                List<AgentScenario> found, List<String> rejected) {
        JsonNode root;
        try {
            root = mapper.readTree(answer);
        } catch (Exception e) {
            rejected.add(area.name() + ": yanıt JSON olarak okunamadı");
            return;
        }

        int index = 0;
        for (JsonNode node : root.path("scenarios")) {
            index++;
            AgentScenario s = new AgentScenario();
            s.id = area.name() + "-" + index;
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
            checkExpectedText(s, pageMessages);

            String requestKey = s.role + " " + pathKey(s) + " " + s.params;
            String problem = validate(s, area);
            if (problem == null && seenRequests.contains(requestKey)) {
                problem = "önceki bir senaryonun aynı isteği tekrar edilmiş";
            }
            if (problem == null && found.size() >= PER_AREA) {
                problem = "bu alan için en fazla " + PER_AREA + " senaryo alınıyor";
            }

            if (problem == null) {
                applyAccessRule(s);
                seenRequests.add(requestKey);
                found.add(s);
            } else {
                rejected.add(s.id + " (" + s.title + "): " + problem);
            }
        }
    }

    private List<String> pageMessages(String requirements) {
        List<String> messages = new ArrayList<>();
        boolean inSection = false;
        for (String line : requirements.split("\n")) {
            if (line.startsWith("## ")) {
                inSection = line.startsWith("## Sayfa mesajları");
            } else if (inSection && line.startsWith("- ")) {
                messages.add(line.substring(2).trim());
            }
        }
        return messages;
    }

    private void checkExpectedText(AgentScenario s, List<String> pageMessages) {
        if (s.expectedText.isBlank()) {
            return;
        }
        String text = s.expectedText.trim().toLowerCase(Locale.ROOT);
        for (String message : pageMessages) {
            if (text.contains(message.toLowerCase(Locale.ROOT))) {
                s.expectedText = message;
                return;
            }
        }
        addNote(s, "Beklenen metin sayfa mesajlarında yok, sadece durum kodu kontrol edildi: \"" + s.expectedText + "\"");
        s.expectedText = "";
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

    private String pathKey(AgentScenario s) {
        String path = s.path.matches("/araclar/\\d+") ? "/araclar/{id}" : s.path;
        return s.method + " " + path;
    }

    private String validate(AgentScenario s, Area area) {
        if (!ROLES.contains(s.role)) {
            return "geçersiz rol: " + s.role;
        }
        if (!STATUSES.contains(s.expectedStatus)) {
            return "geçersiz beklenen durum kodu: " + s.expectedStatus;
        }
        if (s.path.contains("{")) {
            return "adreste {id} yerine gerçek bir araç numarası yazılmalı";
        }
        if (!area.paths().contains(pathKey(s))) {
            return "bu alan için izin verilmeyen adres: " + pathKey(s);
        }
        return null;
    }

    private void applyAccessRule(AgentScenario s) {
        Set<String> allowed = ALLOWED_ROLES.get(s.path);
        boolean protectedPage = allowed != null;
        boolean forbidden = protectedPage && !s.role.equals("ANONIM") && !allowed.contains(s.role);
        boolean toLogin = protectedPage && s.role.equals("ANONIM");
        boolean corrected = false;

        if (forbidden && (s.expectedStatus != 403 || !s.expectedText.equals(NO_ACCESS))) {
            corrected = correct(s, 403, NO_ACCESS);
        } else if (toLogin && (s.expectedStatus != 200 || !s.expectedText.equals("Giriş Yap"))) {
            corrected = correct(s, 200, "Giriş Yap");
        } else if (!forbidden && !toLogin && s.expectedStatus == 403) {
            corrected = correct(s, 200, s.expectedText.equals(NO_ACCESS) ? "" : s.expectedText);
        }

        boolean textFromRule = s.expectedText.isBlank() || s.expectedText.equals(NO_ACCESS)
                || s.expectedText.equals("Giriş Yap");
        s.verified = (protectedPage || corrected) && textFromRule;
    }

    private boolean correct(AgentScenario s, int status, String text) {
        addNote(s, "Beklenti erişim kurallarına göre düzeltildi: " + s.expected() + " yerine "
                + status + (text.isBlank() ? "" : " + \"" + text + "\""));
        s.expectedStatus = status;
        s.expectedText = text;
        return true;
    }

    private void addNote(AgentScenario s, String note) {
        s.note = s.note.isBlank() ? note : s.note + " / " + note;
    }

    private String buildReport(String model, LocalDate today, int existingTestCount, List<AgentScenario> scenarios,
                               List<String> rejected, String summary) {
        long passed = scenarios.stream().filter(s -> s.passed).count();
        StringBuilder r = new StringBuilder();

        r.append("# AI Test Ajanı Raporu\n\n");
        r.append("- Tarih: ").append(today).append("\n");
        r.append("- Model: ").append(model).append(" (Ollama, yerel)\n");
        r.append("- İncelenen mevcut test sayısı: ").append(existingTestCount).append("\n");
        r.append("- Test alanları: ").append(AREAS.stream().map(Area::name).toList()).append("\n");
        r.append("- Üretilen geçerli senaryo: ").append(scenarios.size()).append("\n");
        r.append("- Elenen senaryo: ").append(rejected.size()).append("\n");
        r.append("- Sonuç: ").append(passed).append(" geçti, ")
                .append(scenarios.stream().filter(s -> !s.passed && s.verified).count()).append(" hata, ")
                .append(scenarios.stream().filter(s -> !s.passed && !s.verified).count()).append(" bulgu\n\n");
        r.append("> **HATA:** Beklentisi gereksinimlerdeki erişim kurallarından gelen senaryo kaldı. AI aşaması kırılır, deploy yapılmaz.  \n");
        r.append("> **BULGU:** Beklentisini LLM'in yazdığı senaryo kaldı. Beklentinin kendisi yanlış olabilir. ")
                .append("Build sarı (UNSTABLE) olur, senaryo insan tarafından incelenmelidir.\n\n");

        r.append("## Senaryolar\n\n");
        r.append("| # | Senaryo | Rol | İstek | Beklenen | Beklenti kaynağı | Gerçekleşen | Sonuç |\n");
        r.append("|---|---|---|---|---|---|---|---|\n");
        for (AgentScenario s : scenarios) {
            r.append("| ").append(s.id)
                    .append(" | ").append(cell(s.title))
                    .append(" | ").append(s.role)
                    .append(" | ").append(cell(s.request()))
                    .append(" | ").append(cell(s.expected()))
                    .append(" | ").append(s.source())
                    .append(" | ").append(cell(s.actual()))
                    .append(" | ").append(s.passed ? "✅" : s.verified ? "❌ HATA" : "⚠️ BULGU")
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
                    r.append("### ").append(s.result()).append(": ").append(s.id).append(" - ").append(s.title).append("\n\n");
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