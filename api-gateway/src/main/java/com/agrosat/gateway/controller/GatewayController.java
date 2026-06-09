package com.agrosat.gateway.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/gateway")
@RequiredArgsConstructor
@SecurityRequirement(name = "ApiKeyAuth")
@Tag(name = "API Gateway", description = "Ponto de entrada único — roteia requisições para satellite-service e alert-service")
public class GatewayController {

    @Value("${agrosat.services.satellite}")
    private String satelliteUrl;

    @Value("${agrosat.services.alert}")
    private String alertUrl;

    private final RestTemplate restTemplate;

    // ── Satellite Service ─────────────────────────────────────────────────────

    @GetMapping("/satellite/farms")
    @Operation(summary = "Lista dados satelitais de todas as fazendas")
    public ResponseEntity<Object> getAllFarms() {
        return proxy(satelliteUrl + "/api/v1/satellite/farms", HttpMethod.GET, null);
    }

    @GetMapping("/satellite/farms/{farmId}")
    @Operation(summary = "Dados satelitais de uma fazenda específica")
    public ResponseEntity<Object> getFarm(
            @PathVariable String farmId,
            @RequestParam String name,
            @RequestParam double lat,
            @RequestParam double lon) {
        String url = satelliteUrl + "/api/v1/satellite/farms/" + farmId
                   + "?name=" + name + "&lat=" + lat + "&lon=" + lon;
        return proxy(url, HttpMethod.GET, null);
    }

    @GetMapping("/satellite/coordinates")
    @Operation(summary = "Dados satelitais por coordenadas geográficas")
    public ResponseEntity<Object> getByCoordinates(
            @RequestParam double lat,
            @RequestParam double lon,
            @RequestParam(defaultValue = "Area Monitorada") String name) {
        String url = satelliteUrl + "/api/v1/satellite/coordinates?lat=" + lat + "&lon=" + lon + "&name=" + name;
        return proxy(url, HttpMethod.GET, null);
    }

    // ── Alert Service ─────────────────────────────────────────────────────────

    @GetMapping("/alerts/analyze/all")
    @Operation(summary = "Analisa todas as fazendas e retorna alertas de risco")
    public ResponseEntity<Object> analyzeAll() {
        return proxy(alertUrl + "/api/v1/alerts/analyze/all", HttpMethod.GET, null);
    }

    @PostMapping("/alerts/analyze")
    @Operation(summary = "Analisa um payload de dados satelitais")
    public ResponseEntity<Object> analyzePayload(@RequestBody Map<String, Object> body) {
        return proxy(alertUrl + "/api/v1/alerts/analyze", HttpMethod.POST, body);
    }

    @GetMapping("/alerts/health-summary")
    @Operation(summary = "Resumo executivo do status de todas as fazendas")
    public ResponseEntity<Object> healthSummary() {
        return proxy(alertUrl + "/api/v1/alerts/health-summary", HttpMethod.GET, null);
    }

    // ── Proxy helper ──────────────────────────────────────────────────────────

    private ResponseEntity<Object> proxy(String url, HttpMethod method, Object body) {
        log.info("[api-gateway] Proxying {} -> {}", method, url);
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Object> entity = new HttpEntity<>(body, headers);

            ResponseEntity<Object> response = restTemplate.exchange(url, method, entity, Object.class);
            log.info("[api-gateway] Response: {} from {}", response.getStatusCode(), url);
            return response;

        } catch (HttpClientErrorException e) {
            log.warn("[api-gateway] Client error from downstream: {} {}", e.getStatusCode(), e.getMessage());
            return ResponseEntity.status(e.getStatusCode()).body(
                    Map.of("success", false, "message", "Erro no serviço downstream: " + e.getMessage(),
                           "errorCode", "DOWNSTREAM_CLIENT_ERROR"));
        } catch (RestClientException e) {
            log.error("[api-gateway] Service unavailable: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(
                    Map.of("success", false,
                           "message", "Serviço temporariamente indisponível. Tente novamente em instantes.",
                           "errorCode", "SERVICE_UNAVAILABLE"));
        }
    }
}
