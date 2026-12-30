package com.placement.tracker.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data @NoArgsConstructor @AllArgsConstructor
public class MessageResponse {
    private String message;
    private boolean success;

    public static MessageResponse ok(String msg) {
        return new MessageResponse(msg, true);
    }

    public static MessageResponse fail(String msg) {
        return new MessageResponse(msg, false);
    }
}
