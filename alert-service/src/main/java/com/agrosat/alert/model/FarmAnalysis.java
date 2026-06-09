package com.agrosat.alert.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FarmAnalysis {

    private String farmId;
    private String farmName;
    private Double latitude;
    private Double longitude;
    private Double temperatureCelsius;
    private Double humidity;
    private Double ndvi;
    private Double soilMoisture;
    private Double precipitation;
    private String vegetationStatus;
    private String overallRisk;        // SAFE, LOW, MEDIUM, HIGH, CRITICAL
    private List<Alert> alerts;
    private int alertCount;
    private LocalDateTime analyzedAt;
}
