package com.ocworkdone.passport.application;

@FunctionalInterface
public interface ProcessingProgress {
    void update(ProcessingStage stage, ProcessingStepState state, String errorCode);

    static ProcessingProgress none() {
        return (stage, state, errorCode) -> { };
    }
}
