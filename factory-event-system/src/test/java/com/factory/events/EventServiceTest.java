package com.factory.events;

import com.factory.events.dto.EventBatchRequest;
import com.factory.events.dto.EventBatchResponse;
import com.factory.events.dto.MachineStats;
import com.factory.events.model.Event;
import com.factory.events.repository.EventRepository;
import com.factory.events.service.EventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class EventServiceTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private EventRepository repository;

    @BeforeEach
    void setup() {
        repository.deleteAll();
    }

    @Test
    void testIdenticalDeduplication() {
        EventBatchRequest request = createRequest("E-1", OffsetDateTime.now(), 1000, 0);
        eventService.processBatch(Collections.singletonList(request));
        EventBatchResponse response = eventService.processBatch(Collections.singletonList(request));
        
        assertEquals(1, response.getDeduped());
        assertEquals(1, repository.count());
    }

    @Test
    void testDifferentPayloadUpdate() {
        EventBatchRequest request1 = createRequest("E-1", OffsetDateTime.now(), 1000, 0);
        eventService.processBatch(Collections.singletonList(request1));
        
        EventBatchRequest request2 = createRequest("E-1", OffsetDateTime.now(), 2000, 5);
        EventBatchResponse response = eventService.processBatch(Collections.singletonList(request2));
        
        assertEquals(1, response.getUpdated());
        Event saved = repository.findById("E-1").get();
        assertEquals(2000, saved.getDurationMs());
        assertEquals(5, saved.getDefectCount());
    }

    @Test
    void testInvalidDurationRejected() {
        EventBatchRequest request = createRequest("E-1", OffsetDateTime.now(), -100, 0);
        EventBatchResponse response = eventService.processBatch(Collections.singletonList(request));
        
        assertEquals(1, response.getRejected());
        assertEquals("INVALID_DURATION", response.getRejections().get(0).getReason());
    }

    @Test
    void testFutureEventTimeRejected() {
        EventBatchRequest request = createRequest("E-1", OffsetDateTime.now().plusHours(1), 1000, 0);
        EventBatchResponse response = eventService.processBatch(Collections.singletonList(request));
        
        assertEquals(1, response.getRejected());
        assertEquals("FUTURE_EVENT_TIME", response.getRejections().get(0).getReason());
    }

    @Test
    void testDefectCountMinusOneIgnoredInStats() {
        OffsetDateTime now = OffsetDateTime.now();
        EventBatchRequest r1 = createRequest("E-1", now, 1000, 5);
        EventBatchRequest r2 = createRequest("E-2", now.plusMinutes(1), 1000, -1);
        eventService.processBatch(Arrays.asList(r1, r2));
        
        MachineStats stats = eventService.getMachineStats("M-001", now.minusMinutes(1), now.plusMinutes(2));
        assertEquals(2, stats.getEventsCount());
        assertEquals(5, stats.getDefectsCount());
    }

    @Test
    void testBoundaryCorrectness() {
        OffsetDateTime start = OffsetDateTime.parse("2026-01-01T10:00:00Z");
        OffsetDateTime end = OffsetDateTime.parse("2026-01-01T11:00:00Z");
        
        EventBatchRequest r1 = createRequest("E-1", start, 1000, 0);
        EventBatchRequest r2 = createRequest("E-2", end, 1000, 0);
        eventService.processBatch(Arrays.asList(r1, r2));
        
        MachineStats stats = eventService.getMachineStats("M-001", start, end);
        assertEquals(1, stats.getEventsCount()); // end is exclusive
    }

    @Test
    void testThreadSafety() throws InterruptedException {
        int threads = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        
        for (int i = 0; i < threads; i++) {
            final int id = i;
            executor.submit(() -> {
                EventBatchRequest r = createRequest("E-" + id, OffsetDateTime.now(), 1000, 0);
                eventService.processBatch(Collections.singletonList(r));
            });
        }
        
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);
        
        assertEquals(threads, repository.count());
    }

    @Test
    void testBatchPerformance() {
        List<EventBatchRequest> batch = new java.util.ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            batch.add(createRequest("P-" + i, OffsetDateTime.now(), 1000, 0));
        }
        
        long start = System.currentTimeMillis();
        eventService.processBatch(batch);
        long duration = System.currentTimeMillis() - start;
        
        assertTrue(duration < 1000, "Batch processing took too long: " + duration + "ms");
    }

    private EventBatchRequest createRequest(String id, OffsetDateTime time, long duration, int defects) {
        EventBatchRequest r = new EventBatchRequest();
        r.setEventId(id);
        r.setEventTime(time);
        r.setMachineId("M-001");
        r.setFactoryId("F-001");
        r.setLineId("L-001");
        r.setDurationMs(duration);
        r.setDefectCount(defects);
        return r;
    }
}
