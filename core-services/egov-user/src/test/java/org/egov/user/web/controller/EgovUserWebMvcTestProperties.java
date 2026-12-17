package org.egov.user.web.controller;

import org.springframework.test.context.TestPropertySource;
import java.lang.annotation.*;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@TestPropertySource(properties = {
        "server.servlet.context-path=/user",
        "mobile.number.validation.workaround.enabled=false",
        "otp.validation.register.mandatory=false",
        "citizen.registration.withlogin.enabled=false",
        "egov.user.search.default.size=10",
        "requester.service.host=http://127.0.0.1:9",
        "requester.service.endpoint=/dx/details",
        "access.token.validity.in.minutes=20",
        "refresh.token.validity.in.minutes=30",
        "oauth2.token.format=opaque",
        "security.oauth.client.secret=test-secret",
        "jwt.token.optimize-size=true"
})
public @interface EgovUserWebMvcTestProperties {
}
