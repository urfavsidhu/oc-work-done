package com.ocworkdone.passport.background;

/** Float probability matte in row-major order, values expected in [0, 1]. */
record AlphaMatte(float[] values, int width, int height) { }
