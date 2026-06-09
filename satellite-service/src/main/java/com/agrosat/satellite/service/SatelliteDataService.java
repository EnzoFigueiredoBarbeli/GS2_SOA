package com.agrosat.satellite.service;

import com.agrosat.satellite.model.SatelliteData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class SatelliteDataService {

    @Value("${agrosat.open-meteo.base-url}")
    private String openMeteoBaseUrl;

    private final RestTemplate restTemplate;
    private final Random random = new Random();

    /**
     * Busca dados reais de clima via Open-Meteo e complementa com NDVI simulado
     * (NDVI real exigiria imagens Sentinel-2/Landsat - aqui usamos modelo estatístico)
     */
    public SatelliteData fetchData(String farmId, String farmName, double lat, double lon) {
        log.info("[satellite-service] Fetching data for farm={} lat={} lon={}", farmId, lat, lon);

        double temperature = 25.0;
        double humidity = 60.0;
        double precipitation = 0.0;

        try {
            String url = UriComponentsBuilder.fromHttpUrl(openMeteoBaseUrl)
                    .queryParam("latitude", lat)
                    .queryParam("longitude", lon)
                    .queryParam("current", "temperature_2m,relative_humidity_2m,precipitation")
                    .queryParam("timezone", "America/Sao_Paulo")
                    .toUriString();

            log.debug("[satellite-service] Open-Meteo URL: {}", url);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.getForObject(url, Map.class);

            if (response != null && response.containsKey("current")) {
                @SuppressWarnings("unchecked")
                Map<String, Object> current = (Map<String, Object>) response.get("current");
                temperature = toDouble(current.get("temperature_2m"), 25.0);
                humidity    = toDouble(current.get("relative_humidity_2m"), 60.0);
                precipitation = toDouble(current.get("precipitation"), 0.0);
                log.info("[satellite-service] Open-Meteo OK: temp={}°C hum={}% prec={}mm",
                        temperature, humidity, precipitation);
            }
        } catch (RestClientException e) {
            log.warn("[satellite-service] Open-Meteo unavailable, using fallback values. Error: {}", e.getMessage());
        }

        // NDVI simulado: modelo baseado em temp + umidade + precipitação
        double ndvi = calculateNdvi(temperature, humidity, precipitation);
        double soilMoisture = estimateSoilMoisture(humidity, precipitation);
        String vegetationStatus = classifyVegetation(ndvi);

        SatelliteData data = SatelliteData.builder()
                .farmId(farmId)
                .farmName(farmName)
                .latitude(lat)
                .longitude(lon)
                .temperatureCelsius(round(temperature))
                .humidity(round(humidity))
                .ndvi(round(ndvi))
                .soilMoisture(round(soilMoisture))
                .precipitation(round(precipitation))
                .vegetationStatus(vegetationStatus)
                .capturedAt(LocalDateTime.now())
                .dataSource("Open-Meteo API + NDVI Statistical Model")
                .build();

        log.info("[satellite-service] Data assembled: farm={} ndvi={} status={}", farmId, ndvi, vegetationStatus);
        return data;
    }

    /**
     * Lista todas as fazendas cadastradas com seus últimos dados
     */
    public List<SatelliteData> fetchAllFarms() {
        log.info("[satellite-service] Fetching data for all registered farms");
        return List.of(
                fetchData("FARM-001", "Fazenda São João", -15.7942, -47.8822),  // Brasília region
                fetchData("FARM-002", "Fazenda Santa Clara", -22.9068, -43.1729), // Rio region
                fetchData("FARM-003", "Fazenda Boa Vista", -3.7172, -38.5433)     // Fortaleza region
        );
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    /**
     * Modelo estatístico de NDVI baseado em variáveis climáticas
     * NDVI real = (NIR - RED) / (NIR + RED) via imagens Sentinel-2
     * Aqui: estimativa pela correlação clima × vegetação
     */
    private double calculateNdvi(double temp, double humidity, double precipitation) {
        // Base: vegetação saudável em clima tropical entre 20-30°C
        double base = 0.6;

        // Temperatura muito alta ou muito baixa penaliza
        if (temp > 38) base -= 0.3;
        else if (temp > 32) base -= 0.15;
        else if (temp < 10) base -= 0.25;

        // Umidade baixa = vegetação estressada
        if (humidity < 30) base -= 0.2;
        else if (humidity < 50) base -= 0.1;
        else if (humidity > 80) base += 0.05;

        // Precipitação recente ajuda
        if (precipitation > 5) base += 0.1;
        else if (precipitation > 1) base += 0.05;

        // Pequeno ruído para simular variação real de sensor
        base += (random.nextDouble() - 0.5) * 0.05;

        return Math.max(-1.0, Math.min(1.0, base));
    }

    private double estimateSoilMoisture(double humidity, double precipitation) {
        double base = humidity * 0.5;
        base += precipitation * 2;
        base = Math.min(100, Math.max(0, base));
        return base;
    }

    private String classifyVegetation(double ndvi) {
        if (ndvi >= 0.5)  return "HEALTHY";
        if (ndvi >= 0.2)  return "STRESSED";
        return "CRITICAL";
    }

    private double toDouble(Object value, double fallback) {
        if (value == null) return fallback;
        try { return ((Number) value).doubleValue(); }
        catch (ClassCastException e) { return fallback; }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
