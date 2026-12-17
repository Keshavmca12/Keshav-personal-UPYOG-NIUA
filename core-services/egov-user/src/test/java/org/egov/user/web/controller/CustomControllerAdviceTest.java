package org.egov.user.web.controller;
import org.junit.jupiter.api.Test;
import java.lang.reflect.*;
import static org.junit.jupiter.api.Assertions.*;
class CustomControllerAdviceTest {
    @Test void privateCtor() throws Exception {
        assertTrue(Modifier.isFinal(CustomControllerAdvice.class.getModifiers()));
        Constructor<CustomControllerAdvice> c = CustomControllerAdvice.class.getDeclaredConstructor();
        c.setAccessible(true); c.newInstance();
    }
}
