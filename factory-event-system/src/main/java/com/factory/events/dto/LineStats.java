package com.factory.events.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LineStats {
    private String lineId;
    private long totalDefects;
    private long eventCount;
    private double defectsPercent;
}
