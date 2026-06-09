package com.agrosat.satellite.controller;

import com.agrosat.satellite.model.ApiResponse;
import com.agrosat.satellite.model.SatelliteData;
import com.agrosat.satellite.service.SatelliteDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/satellite")
@RequiredArgsConstructor
@Tag(name = "Satellite Data", description = "Endpoints para coleta de dados satelitais de fazendas")
public class SatelliteController {

    private final SatelliteDataService satelliteDataService;

    @GetMapping("/farms")
    @Operation(summary = "Lista dados de todas as fazendas monitoradas")
    public ResponseEntity<ApiResponse<List<SatelliteData>>> getAllFarms() {
        log.info("GET /api/v1/satellite/farms");
        List<SatelliteData> data = satelliteDataService.fetchAllFarms();
        return ResponseEntity.ok(ApiResponse.ok(data, "Dados coletados de " + data.size() + " fazendas"));
    }

    @GetMapping("/farms/{farmId}")
    @Operation(summary = "Busca dados de uma fazenda específica por ID")
    public ResponseEntity<ApiResponse<SatelliteData>> getFarmById(
            @PathVariable @Parameter(description = "ID da fazenda (ex: FARM-001)") String farmId,
            @RequestParam @Parameter(description = "Nome da fazenda") String name,
            @RequestParam @Parameter(description = "Latitude") double lat,
            @RequestParam @Parameter(description = "Longitude") double lon) {

        log.info("GET /api/v1/satellite/farms/{} lat={} lon={}", farmId, lat, lon);
        SatelliteData data = satelliteDataService.fetchData(farmId, name, lat, lon);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @GetMapping("/coordinates")
    @Operation(summary = "Busca dados satelitais por coordenadas geográficas")
    public ResponseEntity<ApiResponse<SatelliteData>> getByCoordinates(
            @RequestParam @Parameter(description = "Latitude") double lat,
            @RequestParam @Parameter(description = "Longitude") double lon,
            @RequestParam(defaultValue = "Area Monitorada") @Parameter(description = "Nome da área") String name) {

        log.info("GET /api/v1/satellite/coordinates lat={} lon={}", lat, lon);
        SatelliteData data = satelliteDataService.fetchData("COORD-" + System.currentTimeMillis(), name, lat, lon);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }
}
