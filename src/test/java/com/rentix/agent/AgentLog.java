package com.rentix.agent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class AgentLog {

    private final Path dir;
    private final StringBuilder llmLog = new StringBuilder("# AI Test Ajanı - LLM İstekleri ve Yanıtları\n\n");
    private int callCount = 0;

    public AgentLog(Path dir) throws IOException {
        this.dir = dir;
        Files.createDirectories(dir);
    }

    public void logLlmCall(String step, String model, String prompt, String response, long millis) {
        callCount++;
        llmLog.append("## ").append(callCount).append(". ").append(step).append("\n\n")
                .append("- Model: ").append(model).append("\n")
                .append("- Süre: ").append(millis).append(" ms\n\n")
                .append("### Prompt\n\n```\n").append(prompt).append("\n```\n\n")
                .append("### Yanıt\n\n```\n").append(response).append("\n```\n\n");
        System.out.println("[AI-AGENT] LLM çağrısı: " + step + " (" + millis + " ms)");
    }

    public void write(String fileName, String content) throws IOException {
        Files.writeString(dir.resolve(fileName), content);
    }

    public void writeLlmLog() throws IOException {
        write("llm-log.md", llmLog.toString());
    }
}