package com.ocworkdone.passport.image;

public class ImageValidationException extends RuntimeException {
    private final String code;
    public ImageValidationException(String message) { this("INVALID_IMAGE", message); }
    public ImageValidationException(String code, String message) { super(message); this.code = code; }
    public String code() { return code; }
}
