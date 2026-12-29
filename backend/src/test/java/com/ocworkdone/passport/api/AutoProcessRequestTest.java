package com.ocworkdone.passport.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

class AutoProcessRequestTest {
    @Test void defaultsInitialPhotoQuantityToSixButKeepsExplicitQuantity() {
        AutoProcessRequest defaults = new AutoProcessRequest(null, null, null, null, null, null, null);
        AutoProcessRequest explicit = new AutoProcessRequest(25, null, null, null, null, null, null);
        assertEquals(6, defaults.effectiveQuantity());
        assertEquals(25, explicit.effectiveQuantity());
    }
}
