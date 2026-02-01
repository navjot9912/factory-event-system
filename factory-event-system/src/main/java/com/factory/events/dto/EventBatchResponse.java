package com.factory.events.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class EventBatchResponse {
    private int accepted;
    private int deduped;
    private int updated;
    private int rejected;
    private List<Rejection> rejections;

    @Data
    @Builder
    public static class Rejection {
        private String eventId;
        private String reason;
    }
}
