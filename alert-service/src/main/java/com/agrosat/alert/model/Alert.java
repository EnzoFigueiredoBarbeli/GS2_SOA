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
public class Alert {

    public enum Severity { LOW, MEDIUM, HIGH, CRITICAL }
    public enum AlertType { TEMPERATURE, HUMIDITY, NDVI, VEGETATION, PRECIPITATION }

    private String alertId;
    private String farmId;
    private String farmName;
    private AlertType type;
    private Severity severity;
    private String title;
    private String description;
    private String recommendation;
    private Double triggeredValue;
    private Double threshold;
    private LocalDateTime triggeredAt;
}
