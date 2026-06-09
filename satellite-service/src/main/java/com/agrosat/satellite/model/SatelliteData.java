package com.agrosat.satellite.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SatelliteData {

    private String farmId;
    private String farmName;
    private Double latitude;
    private Double longitude;
    private Double temperatureCelsius;
    private Double humidity;
    private Double ndvi;           // Normalized Difference Vegetation Index (-1 a 1)
    private Double soilMoisture;   // % estimado
    private Double precipitation;  // mm
    private String vegetationStatus; // HEALTHY, STRESSED, CRITICAL
    private LocalDateTime capturedAt;
    private String dataSource;
}
