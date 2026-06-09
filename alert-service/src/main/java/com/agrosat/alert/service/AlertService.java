package com.agrosat.alert.service;

import com.agrosat.alert.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertService {

    @Value("${agrosat.satellite-service.base-url}")
    private String satelliteServiceUrl;

    @Value("${agrosat.api-key}")
    private String apiKey;

    private final RestTemplate restTemplate;

    // ── Análise completa chamando satellite-service ───────────────────────────

    public List<FarmAnalysis> analyzeAllFarms() {
        log.info("[alert-service] Requesting all farms from satellite-service");
        List<SatelliteData> farms = fetchAllFarmsFromSatelliteService();
        List<FarmAnalysis> analyses = new ArrayList<>();
        for (SatelliteData farm : farms) {
            analyses.add(analyze(farm));
        }
        log.info("[alert-service] Analyzed {} farms", analyses.size());
        return analyses;
    }

    public FarmAnalysis analyzeFromPayload(SatelliteData data) {
        log.info("[alert-service] Analyzing payload for farm={}", data.getFarmId());
        return analyze(data);
    }

    // ── Motor de alertas ─────────────────────────────────────────────────────

    private FarmAnalysis analyze(SatelliteData data) {
        List<Alert> alerts = new ArrayList<>();

        // 1. NDVI — índice de saúde da vegetação
        if (data.getNdvi() != null) {
            if (data.getNdvi() < 0.2) {
                alerts.add(Alert.builder()
                        .alertId(UUID.randomUUID().toString())
                        .farmId(data.getFarmId())
                        .farmName(data.getFarmName())
                        .type(Alert.AlertType.NDVI)
                        .severity(Alert.Severity.CRITICAL)
                        .title("Vegetação em colapso")
                        .description(String.format("NDVI=%.2f indica vegetação morta ou solo exposto.", data.getNdvi()))
                        .recommendation("Verificar irrigação emergencial e análise de solo. Possível perda total da safra.")
                        .triggeredValue(data.getNdvi())
                        .threshold(0.2)
                        .triggeredAt(LocalDateTime.now())
                        .build());
            } else if (data.getNdvi() < 0.5) {
                alerts.add(Alert.builder()
                        .alertId(UUID.randomUUID().toString())
                        .farmId(data.getFarmId())
                        .farmName(data.getFarmName())
                        .type(Alert.AlertType.NDVI)
                        .severity(Alert.Severity.MEDIUM)
                        .title("Vegetação estressada")
                        .description(String.format("NDVI=%.2f indica estresse hídrico ou nutricional.", data.getNdvi()))
                        .recommendation("Avaliar irrigação e adubação. Monitorar nos próximos 3 dias.")
                        .triggeredValue(data.getNdvi())
                        .threshold(0.5)
                        .triggeredAt(LocalDateTime.now())
                        .build());
            }
        }

        // 2. Temperatura
        if (data.getTemperatureCelsius() != null) {
            if (data.getTemperatureCelsius() > 38) {
                alerts.add(Alert.builder()
                        .alertId(UUID.randomUUID().toString())
                        .farmId(data.getFarmId())
                        .farmName(data.getFarmName())
                        .type(Alert.AlertType.TEMPERATURE)
                        .severity(Alert.Severity.HIGH)
                        .title("Temperatura crítica")
                        .description(String.format("Temperatura de %.1f°C acima do limite seguro (38°C).", data.getTemperatureCelsius()))
                        .recommendation("Acionar irrigação de resfriamento. Proteção contra calor extremo.")
                        .triggeredValue(data.getTemperatureCelsius())
                        .threshold(38.0)
                        .triggeredAt(LocalDateTime.now())
                        .build());
            } else if (data.getTemperatureCelsius() > 35) {
                alerts.add(Alert.builder()
                        .alertId(UUID.randomUUID().toString())
                        .farmId(data.getFarmId())
                        .farmName(data.getFarmName())
                        .type(Alert.AlertType.TEMPERATURE)
                        .severity(Alert.Severity.MEDIUM)
                        .title("Temperatura elevada")
                        .description(String.format("Temperatura de %.1f°C pode causar estresse térmico.", data.getTemperatureCelsius()))
                        .recommendation("Monitorar consumo hídrico e aumentar irrigação.")
                        .triggeredValue(data.getTemperatureCelsius())
                        .threshold(35.0)
                        .triggeredAt(LocalDateTime.now())
                        .build());
            }
        }

        // 3. Umidade
        if (data.getHumidity() != null && data.getHumidity() < 30) {
            alerts.add(Alert.builder()
                    .alertId(UUID.randomUUID().toString())
                    .farmId(data.getFarmId())
                    .farmName(data.getFarmName())
                    .type(Alert.AlertType.HUMIDITY)
                    .severity(Alert.Severity.HIGH)
                    .title("Umidade relativa crítica")
                    .description(String.format("Umidade de %.1f%% muito abaixo do mínimo (30%%).", data.getHumidity()))
                    .recommendation("Irrigação urgente e verificar previsão de chuvas.")
                    .triggeredValue(data.getHumidity())
                    .threshold(30.0)
                    .triggeredAt(LocalDateTime.now())
                    .build());
        }

        // Determina risco geral
        String overallRisk = calculateOverallRisk(alerts);

        return FarmAnalysis.builder()
                .farmId(data.getFarmId())
                .farmName(data.getFarmName())
                .latitude(data.getLatitude())
                .longitude(data.getLongitude())
                .temperatureCelsius(data.getTemperatureCelsius())
                .humidity(data.getHumidity())
                .ndvi(data.getNdvi())
                .soilMoisture(data.getSoilMoisture())
                .precipitation(data.getPrecipitation())
                .vegetationStatus(data.getVegetationStatus())
                .overallRisk(overallRisk)
                .alerts(alerts)
                .alertCount(alerts.size())
                .analyzedAt(LocalDateTime.now())
                .build();
    }

    private String calculateOverallRisk(List<Alert> alerts) {
        if (alerts.isEmpty()) return "SAFE";
        boolean hasCritical = alerts.stream().anyMatch(a -> a.getSeverity() == Alert.Severity.CRITICAL);
        boolean hasHigh     = alerts.stream().anyMatch(a -> a.getSeverity() == Alert.Severity.HIGH);
        boolean hasMedium   = alerts.stream().anyMatch(a -> a.getSeverity() == Alert.Severity.MEDIUM);
        if (hasCritical) return "CRITICAL";
        if (hasHigh)     return "HIGH";
        if (hasMedium)   return "MEDIUM";
        return "LOW";
    }

    // ── Comunicação com satellite-service (com fallback) ─────────────────────

    @SuppressWarnings("unchecked")
    private List<SatelliteData> fetchAllFarmsFromSatelliteService() {
        String url = satelliteServiceUrl + "/api/v1/satellite/farms";
        log.info("[alert-service] Calling satellite-service: {}", url);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-API-Key", apiKey);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {});

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Object dataObj = response.getBody().get("data");
                if (dataObj instanceof List<?> list) {
                    // Deserialize manually via Jackson (simpler approach)
                    com.fasterxml.jackson.databind.ObjectMapper mapper =
                            new com.fasterxml.jackson.databind.ObjectMapper();
                    mapper.findAndRegisterModules();
                    List<SatelliteData> result = new ArrayList<>();
                    for (Object item : list) {
                        result.add(mapper.convertValue(item, SatelliteData.class));
                    }
                    log.info("[alert-service] Received {} farms from satellite-service", result.size());
                    return result;
                }
            }
        } catch (RestClientException e) {
            log.warn("[alert-service] satellite-service unavailable: {}. Using fallback data.", e.getMessage());
        }

        // Fallback: dados simulados caso satellite-service esteja offline
        return getFallbackData();
    }

    private List<SatelliteData> getFallbackData() {
        log.info("[alert-service] Using fallback satellite data");
        SatelliteData d1 = new SatelliteData();
        d1.setFarmId("FARM-001"); d1.setFarmName("Fazenda São João (fallback)");
        d1.setLatitude(-15.79); d1.setLongitude(-47.88);
        d1.setTemperatureCelsius(29.5); d1.setHumidity(55.0);
        d1.setNdvi(0.62); d1.setSoilMoisture(40.0); d1.setPrecipitation(0.0);
        d1.setVegetationStatus("HEALTHY");

        SatelliteData d2 = new SatelliteData();
        d2.setFarmId("FARM-002"); d2.setFarmName("Fazenda Santa Clara (fallback)");
        d2.setLatitude(-22.90); d2.setLongitude(-43.17);
        d2.setTemperatureCelsius(36.5); d2.setHumidity(25.0);
        d2.setNdvi(0.18); d2.setSoilMoisture(15.0); d2.setPrecipitation(0.0);
        d2.setVegetationStatus("CRITICAL");

        return List.of(d1, d2);
    }
}
