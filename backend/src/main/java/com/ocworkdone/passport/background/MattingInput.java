package com.ocworkdone.passport.background;

import java.nio.FloatBuffer;

/** Tensor data and reversible letterbox geometry for a fixed-size model. */
record MattingInput(FloatBuffer tensor, int sourceWidth, int sourceHeight, int resizedWidth,
                    int resizedHeight, int inferenceWidth, int inferenceHeight,
                    int leftPadding, int topPadding) { }
