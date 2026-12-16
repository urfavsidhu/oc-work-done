package com.ocworkdone.shared.exceptions;

import java.time.Instant;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String title,
        String detail,
        String path) {
}
