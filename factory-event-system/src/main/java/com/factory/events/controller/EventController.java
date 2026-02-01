package com.factory.events.controller;

import com.factory.events.dto.*;
import com.factory.events.service.EventService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.OffsetDateTime;
import java.util.List;

@RestController
@RequestMapping
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping("/events/batch")
    public EventBatchResponse ingestBatch(@RequestBody List<EventBatchRequest> requests) {
        return eventService.processBatch(requests);
    }

    @GetMapping("/stats")
    public MachineStats getStats(
            @RequestParam String machineId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime end) {
        return eventService.getMachineStats(machineId, start, end);
    }

    @GetMapping("/stats/top-defect-lines")
    public List<LineStats> getTopDefectLines(
            @RequestParam String factoryId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "10") int limit) {
        return eventService.getTopDefectLines(factoryId, from, to, limit);
    }
}
