package com.factory.events.repository;

import com.factory.events.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, String> {
    List<Event> findByMachineIdAndEventTimeBetween(String machineId, OffsetDateTime start, OffsetDateTime end);
    List<Event> findByFactoryIdAndEventTimeBetween(String factoryId, OffsetDateTime start, OffsetDateTime end);
}
