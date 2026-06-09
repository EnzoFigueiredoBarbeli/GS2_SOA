package com.agrosat.alert.controller;

import com.agrosat.alert.model.*;
import com.agrosat.alert.service.AlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
@Tag(name = "Alert Service", description = "Análise de risco e geração de alertas para fazendas monitoradas")
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/analyze/all")
    @Operation(summary = "Analisa todas as fazendas e retorna alertas",
               description = "Chama o satellite-service, obtém dados reais e classifica riscos")
    public ResponseEntity<ApiResponse<List<FarmAnalysis>>> analyzeAll() {
        log.info("GET /api/v1/alerts/analyze/all");
        List<FarmAnalysis> analyses = alertService.analyzeAllFarms();
        long totalAlerts = analyses.stream().mapToLong(FarmAnalysis::getAlertCount).sum();
        return ResponseEntity.ok(ApiResponse.ok(analyses,
                String.format("Análise concluída: %d fazendas, %d alertas gerados", analyses.size(), totalAlerts)));
    }

    @PostMapping("/analyze")
    @Operation(summary = "Analisa um payload de dados satelitais e retorna alertas",
               description = "Recebe dados do satellite-service e processa classificação de risco")
    public ResponseEntity<ApiResponse<FarmAnalysis>> analyzePayload(@RequestBody SatelliteData data) {
        log.info("POST /api/v1/alerts/analyze farmId={}", data.getFarmId());
        FarmAnalysis analysis = alertService.analyzeFromPayload(data);
        return ResponseEntity.ok(ApiResponse.ok(analysis,
                String.format("Análise concluída: risco=%s, alertas=%d", analysis.getOverallRisk(), analysis.getAlertCount())));
    }

    @GetMapping("/health-summary")
    @Operation(summary = "Resumo executivo do status de todas as fazendas")
    public ResponseEntity<ApiResponse<Object>> healthSummary() {
        log.info("GET /api/v1/alerts/health-summary");
        List<FarmAnalysis> analyses = alertService.analyzeAllFarms();

        long safe     = analyses.stream().filter(a -> "SAFE".equals(a.getOverallRisk())).count();
        long low      = analyses.stream().filter(a -> "LOW".equals(a.getOverallRisk())).count();
        long medium   = analyses.stream().filter(a -> "MEDIUM".equals(a.getOverallRisk())).count();
        long high     = analyses.stream().filter(a -> "HIGH".equals(a.getOverallRisk())).count();
        long critical = analyses.stream().filter(a -> "CRITICAL".equals(a.getOverallRisk())).count();

        var summary = new java.util.LinkedHashMap<String, Object>();
        summary.put("totalFarms", analyses.size());
        summary.put("safe", safe);
        summary.put("low", low);
        summary.put("medium", medium);
        summary.put("high", high);
        summary.put("critical", critical);
        summary.put("totalAlerts", analyses.stream().mapToLong(FarmAnalysis::getAlertCount).sum());
        summary.put("generatedAt", java.time.LocalDateTime.now());

        return ResponseEntity.ok(ApiResponse.ok(summary));
    }
}
