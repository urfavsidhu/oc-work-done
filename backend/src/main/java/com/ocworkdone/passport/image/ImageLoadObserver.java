package com.ocworkdone.passport.image;

public interface ImageLoadObserver {
    default void imageValidated() { }
    default void orientationNormalized() { }
}
