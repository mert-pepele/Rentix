package com.rentix.agent;

import java.util.LinkedHashMap;
import java.util.Map;

public class AgentScenario {

    public String id;
    public String title;
    public String reason;
    public String role;
    public String method;
    public String path;
    public Map<String, String> params = new LinkedHashMap<>();
    public int expectedStatus;
    public String expectedText = "";
    public String note = "";

    public int actualStatus;
    public String actualUrl = "";
    public String pageText = "";
    public String body = "";
    public boolean passed;
    public boolean verified;
    public String error = "";
    public String analysis = "";

    public String request() {
        return method + " " + path + (params.isEmpty() ? "" : " " + params);
    }

    public String expected() {
        return expectedStatus + (expectedText.isBlank() ? "" : " + \"" + expectedText + "\"");
    }

    public String source() {
        return verified ? "Erişim kuralı" : "LLM";
    }

    public String result() {
        if (passed) {
            return "GEÇTİ";
        }
        return verified ? "HATA" : "BULGU";
    }

    public String actual() {
        if (!error.isBlank()) {
            return "HATA: " + error;
        }
        return actualStatus + " (" + actualUrl + ")";
    }
}