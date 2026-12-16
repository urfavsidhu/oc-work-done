package com.ocworkdone.shared.exceptions;

import java.time.Instant;
import java.util.List;

public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String code,
        String title,
        String detail,
        String path,
        List<ApiErrorDetail> errors) {
    public ApiErrorResponse { errors = List.copyOf(errors); }
}
