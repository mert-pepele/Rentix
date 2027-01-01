package com.rentix.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class OllamaClient {

    private final String baseUrl;
    private final String model;
    private final AgentLog log;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public OllamaClient(String baseUrl, String model, AgentLog log) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.log = log;
    }

    public String generate(String step, String prompt, boolean json) throws Exception {
        ObjectNode body = mapper.createObjectNode();
        body.put("model", model);
        body.put("prompt", prompt);
        body.put("stream", false);
        if (json) {
            body.put("format", "json");
        }
        ObjectNode options = body.putObject("options");
        options.put("temperature", 0);
        options.put("seed", 42);
        options.put("num_ctx", 8192);
        options.put("num_predict", 2048);

        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/generate"))
                .timeout(Duration.ofMinutes(3))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                .build();

        long start = System.currentTimeMillis();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (ConnectException e) {
            throw new IllegalStateException("Ollama'ya bağlanılamadı (" + baseUrl + "). Ollama çalışıyor mu?", e);
        }
        long millis = System.currentTimeMillis() - start;

        if (response.statusCode() != 200) {
            throw new IllegalStateException("Ollama hata döndürdü: " + response.statusCode() + " " + response.body());
        }

        String text = mapper.readTree(response.body()).path("response").asText();
        log.logLlmCall(step, model, prompt, text, millis);
        return text;
    }
}