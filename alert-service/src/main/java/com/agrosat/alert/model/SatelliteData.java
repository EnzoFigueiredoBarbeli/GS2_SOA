package com.agrosat.alert.model;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class SatelliteData {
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
    private LocalDateTime capturedAt;
    private String dataSource;
}
