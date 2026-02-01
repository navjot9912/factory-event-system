package com.factory.events.dto;

import lombok.Builder;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Builder
public class MachineStats {
    private String machineId;
    private OffsetDateTime start;
    private OffsetDateTime end;
    private long eventsCount;
    private long defectsCount;
    private double avgDefectRate;
    private String status;
}
