package com.factory.events.service;

import com.factory.events.dto.*;
import com.factory.events.model.Event;
import com.factory.events.repository.EventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class EventService {

    private final EventRepository repository;

    public EventService(EventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public synchronized EventBatchResponse processBatch(List<EventBatchRequest> requests) {
        int accepted = 0;
        int deduped = 0;
        int updated = 0;
        int rejected = 0;
        List<EventBatchResponse.Rejection> rejections = new ArrayList<>();

        for (EventBatchRequest request : requests) {
            String rejectionReason = validate(request);
            if (rejectionReason != null) {
                rejected++;
                rejections.add(EventBatchResponse.Rejection.builder()
                        .eventId(request.getEventId())
                        .reason(rejectionReason)
                        .build());
                continue;
            }

            Optional<Event> existing = repository.findById(request.getEventId());
            if (existing.isPresent()) {
                Event current = existing.get();
                if (isIdentical(current, request)) {
                    deduped++;
                } else {
                    updateEvent(current, request);
                    repository.save(current);
                    updated++;
                }
            } else {
                Event newEvent = createEvent(request);
                repository.save(newEvent);
                accepted++;
            }
        }

        return EventBatchResponse.builder()
                .accepted(accepted)
                .deduped(deduped)
                .updated(updated)
                .rejected(rejected)
                .rejections(rejections)
                .build();
    }

    public MachineStats getMachineStats(String machineId, OffsetDateTime start, OffsetDateTime end) {
        List<Event> events = repository.findByMachineIdAndEventTimeBetween(machineId, start, end);
        
        long eventsCount = events.size();
        long defectsCount = events.stream()
                .filter(e -> e.getDefectCount() != -1)
                .mapToLong(Event::getDefectCount)
                .sum();

        double hours = Duration.between(start, end).toSeconds() / 3600.0;
        double avgDefectRate = hours > 0 ? defectsCount / hours : 0;
        String status = avgDefectRate < 2.0 ? "Healthy" : "Warning";

        return MachineStats.builder()
                .machineId(machineId)
                .start(start)
                .end(end)
                .eventsCount(eventsCount)
                .defectsCount(defectsCount)
                .avgDefectRate(Math.round(avgDefectRate * 10.0) / 10.0)
                .status(status)
                .build();
    }

    public List<LineStats> getTopDefectLines(String factoryId, OffsetDateTime from, OffsetDateTime to, int limit) {
        List<Event> events = repository.findByFactoryIdAndEventTimeBetween(factoryId, from, to);

        Map<String, List<Event>> eventsByLine = events.stream()
                .filter(e -> e.getLineId() != null)
                .collect(Collectors.groupingBy(Event::getLineId));

        return eventsByLine.entrySet().stream()
                .map(entry -> {
                    String lineId = entry.getKey();
                    List<Event> lineEvents = entry.getValue();
                    long totalDefects = lineEvents.stream()
                            .filter(e -> e.getDefectCount() != -1)
                            .mapToLong(Event::getDefectCount)
                            .sum();
                    long count = lineEvents.size();
                    double percent = count > 0 ? (totalDefects * 100.0) / count : 0;

                    return LineStats.builder()
                            .lineId(lineId)
                            .totalDefects(totalDefects)
                            .eventCount(count)
                            .defectsPercent(Math.round(percent * 100.0) / 100.0)
                            .build();
                })
                .sorted(Comparator.comparingDouble(LineStats::getDefectsPercent).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    private String validate(EventBatchRequest request) {
        if (request.getDurationMs() < 0 || request.getDurationMs() > 6 * 3600 * 1000) {
            return "INVALID_DURATION";
        }
        if (request.getEventTime().isAfter(OffsetDateTime.now().plusMinutes(15))) {
            return "FUTURE_EVENT_TIME";
        }
        return null;
    }

    private boolean isIdentical(Event existing, EventBatchRequest request) {
        return existing.getEventTime().equals(request.getEventTime()) &&
                existing.getMachineId().equals(request.getMachineId()) &&
                existing.getDurationMs() == request.getDurationMs() &&
                existing.getDefectCount() == request.getDefectCount();
    }

    private void updateEvent(Event existing, EventBatchRequest request) {
        existing.setEventTime(request.getEventTime());
        existing.setReceivedTime(OffsetDateTime.now());
        existing.setMachineId(request.getMachineId());
        existing.setLineId(request.getLineId());
        existing.setFactoryId(request.getFactoryId());
        existing.setDurationMs(request.getDurationMs());
        existing.setDefectCount(request.getDefectCount());
    }

    private Event createEvent(EventBatchRequest request) {
        return Event.builder()
                .eventId(request.getEventId())
                .eventTime(request.getEventTime())
                .receivedTime(OffsetDateTime.now())
                .machineId(request.getMachineId())
                .lineId(request.getLineId())
                .factoryId(request.getFactoryId())
                .durationMs(request.getDurationMs())
                .defectCount(request.getDefectCount())
                .build();
    }
}
