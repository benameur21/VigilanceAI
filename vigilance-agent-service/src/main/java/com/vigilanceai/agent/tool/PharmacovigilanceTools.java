package com.vigilanceai.agent.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PharmacovigilanceTools {

    private final RestClient restClient;

    public PharmacovigilanceTools(@Value("${vigilance.data-service.url:http://localhost:9090}") String dataServiceUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(dataServiceUrl)
                .build();
    }

    @Tool(description = "List all drugs registered in the VigilanceAI pharmacovigilance database.")
    public List<Map<String, Object>> listAllDrugs() {
        return restClient.get()
                .uri("/api/drugs")
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    @Tool(description = "Find adverse drug reaction (ADR) reports for a specific drug by its name.")
    public Object getAdverseReportsByDrug(
            @ToolParam(description = "Exact or partial drug name, e.g. Amoxicillin, Ibuprofen, Warfarin")
            String drugName
    ) {
        Map<String, Object> drug = findDrugByName(drugName);
        if (drug == null) {
            return Map.of("found", false, "message", "No drug found matching: " + drugName);
        }
        Object drugId = drug.get("id");
        List<Map<String, Object>> reports = restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/reports").queryParam("drugId", drugId).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        return Map.of(
                "found", true,
                "drug", drug,
                "count", reports == null ? 0 : reports.size(),
                "reports", reports == null ? List.of() : reports
        );
    }

    @Tool(description = "Get the exact count and severity breakdown of ADR reports for a specific drug.")
    public Object countAdverseReportsByDrug(
            @ToolParam(description = "Drug name to count ADR reports for, e.g. Amoxicillin")
            String drugName
    ) {
        Map<String, Object> drug = findDrugByName(drugName);
        if (drug == null) {
            return Map.of("found", false, "count", 0, "message", "No drug found matching: " + drugName);
        }
        Object drugId = drug.get("id");
        List<Map<String, Object>> reports = restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/reports").queryParam("drugId", drugId).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
        List<Map<String, Object>> safeReports = reports == null ? List.of() : reports;
        Map<String, Long> bySeverity = safeReports.stream()
                .collect(Collectors.groupingBy(
                        r -> String.valueOf(r.getOrDefault("severity", "UNKNOWN")),
                        Collectors.counting()
                ));
        return Map.of(
                "found", true,
                "drugName", drug.get("name"),
                "totalReports", safeReports.size(),
                "bySeverity", bySeverity
        );
    }

    @Tool(description = "List all adverse drug reaction (ADR) reports filtered by severity level.")
    public List<Map<String, Object>> getAdverseReportsBySeverity(
            @ToolParam(description = "Severity level: MILD, MODERATE, SEVERE, or LIFE_THREATENING")
            String severity
    ) {
        String normalized = severity.trim().toUpperCase();
        return restClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/reports").queryParam("severity", normalized).build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() {});
    }

    private Map<String, Object> findDrugByName(String drugName) {
        List<Map<String, Object>> drugs = listAllDrugs();
        if (drugs == null || drugName == null) {
            return null;
        }
        String target = drugName.trim().toLowerCase();
        return drugs.stream()
                .filter(d -> {
                    String name = String.valueOf(d.getOrDefault("name", "")).toLowerCase();
                    return name.equals(target) || name.contains(target);
                })
                .findFirst()
                .orElse(null);
    }
}
