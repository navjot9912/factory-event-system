package com.factory.events.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Entity
@Table(name = "events")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Event {
    @Id
    private String eventId;
    private OffsetDateTime eventTime;
    private OffsetDateTime receivedTime;
    private String machineId;
    private String lineId;
    private String factoryId;
    private long durationMs;
    private int defectCount;
}
