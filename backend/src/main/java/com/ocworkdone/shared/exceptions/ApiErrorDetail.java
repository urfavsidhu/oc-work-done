package com.ocworkdone.shared.exceptions;

public record ApiErrorDetail(String field, String code, String message) { }
