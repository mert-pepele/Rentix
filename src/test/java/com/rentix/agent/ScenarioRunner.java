package com.rentix.agent;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ScenarioRunner {

    private static final Map<String, String[]> USERS = Map.of(
            "MUSTERI", new String[]{"musteri", "musteri123"},
            "PERSONEL", new String[]{"personel", "personel123"},
            "ADMIN", new String[]{"admin", "admin123"}
    );
    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");
    private static final Pattern DATE_TOKEN = Pattern.compile("TODAY([+-]\\d+)?");

    private final String baseUrl;
    private final LocalDate today;

    public ScenarioRunner(String baseUrl, LocalDate today) {
        this.baseUrl = baseUrl;
        this.today = today;
    }

    public void run(AgentScenario scenario) {
        try {
            HttpClient client = HttpClient.newBuilder()
                    .version(HttpClient.Version.HTTP_1_1)
                    .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            if (!scenario.role.equals("ANONIM")) {
                login(client, USERS.get(scenario.role));
            }

            Map<String, String> params = resolveDates(scenario.params);
            HttpResponse<String> response;

            if (scenario.method.equals("GET")) {
                String query = params.isEmpty() ? "" : "?" + encode(params);
                HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + scenario.path + query))
                        .header("Accept", "text/html")
                        .GET()
                        .build();
                response = client.send(request, HttpResponse.BodyHandlers.ofString());
            } else {
                params.put("_csrf", csrfToken(client));
                response = post(client, scenario.path, params);
            }

            URI finalUri = response.uri();
            scenario.actualStatus = response.statusCode();
            scenario.actualUrl = finalUri.getPath() + (finalUri.getQuery() == null ? "" : "?" + finalUri.getQuery());
            scenario.body = response.body();
            scenario.pageText = toText(response.body());

            boolean statusOk = scenario.actualStatus == scenario.expectedStatus;
            boolean textOk = scenario.expectedText.isBlank() || scenario.pageText.contains(scenario.expectedText);
            scenario.passed = statusOk && textOk;
        } catch (Exception e) {
            scenario.passed = false;
            scenario.error = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    private void login(HttpClient client, String[] user) throws Exception {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("username", user[0]);
        form.put("password", user[1]);
        form.put("_csrf", csrfToken(client));

        HttpResponse<String> response = post(client, "/login", form);
        if (!response.uri().getPath().equals("/panel")) {
            throw new IllegalStateException("Giriş yapılamadı: " + user[0] + " (durum " + response.statusCode()
                    + ", adres " + response.uri().getPath() + ")");
        }
    }

    private String csrfToken(HttpClient client) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/login"))
                .header("Accept", "text/html")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        Matcher matcher = CSRF.matcher(response.body());
        if (!matcher.find()) {
            throw new IllegalStateException("CSRF token bulunamadı");
        }
        return matcher.group(1);
    }

    private HttpResponse<String> post(HttpClient client, String path, Map<String, String> form) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Accept", "text/html")
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(encode(form)))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private Map<String, String> resolveDates(Map<String, String> params) {
        Map<String, String> result = new LinkedHashMap<>();
        params.forEach((key, value) -> {
            Matcher matcher = DATE_TOKEN.matcher(value);
            if (matcher.matches()) {
                int days = matcher.group(1) == null ? 0 : Integer.parseInt(matcher.group(1));
                result.put(key, today.plusDays(days).toString());
            } else {
                result.put(key, value);
            }
        });
        return result;
    }

    private String encode(Map<String, String> params) {
        return params.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    private String toText(String html) {
        return html.replaceAll("(?s)<script.*?</script>", " ")
                .replaceAll("(?s)<style.*?</style>", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&#39;", "'")
                .replace("&quot;", "\"")
                .replace("&amp;", "&")
                .replaceAll("\\s+", " ")
                .trim();
    }
}