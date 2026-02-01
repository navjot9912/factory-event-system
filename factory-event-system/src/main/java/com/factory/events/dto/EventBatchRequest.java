package com.factory.events.dto;

import lombok.Data;
import java.time.OffsetDateTime;

@Data
public class EventBatchRequest {
    private String eventId;
    private OffsetDateTime eventTime;
    private String machineId;
    private String lineId;
    private String factoryId;
    private long durationMs;
    private int defectCount;
}
