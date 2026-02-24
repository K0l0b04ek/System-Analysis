package com.photosalon.api.model.dto;

import lombok.*;

@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class StatusUpdateRequest {
    private String status; // NEW, PRINTING, READY, DONE, CANCELLED
}