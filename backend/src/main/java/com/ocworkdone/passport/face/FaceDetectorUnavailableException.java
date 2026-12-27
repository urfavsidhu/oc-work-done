package com.ocworkdone.passport.face;

public class FaceDetectorUnavailableException extends RuntimeException {
    public FaceDetectorUnavailableException() { super("No local face detector is configured"); }
    public FaceDetectorUnavailableException(String message, Throwable cause) { super(message, cause); }
}
