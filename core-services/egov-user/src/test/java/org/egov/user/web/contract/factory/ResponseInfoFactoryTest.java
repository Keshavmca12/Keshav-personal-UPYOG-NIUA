package org.egov.user.web.contract.factory;
import org.egov.common.contract.request.RequestInfo;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ResponseInfoFactoryTest {
    ResponseInfoFactory f = new ResponseInfoFactory();
    @Test void success() { assertEquals("successful", f.createResponseInfoFromRequestInfo(RequestInfo.builder().apiId("a").ver("1").msgId("m").ts(1L).build(), true).getStatus()); }
    @Test void nullInfo_throwsWhenParsingEmptyTimestamp() {
        org.junit.jupiter.api.Assertions.assertThrows(NumberFormatException.class,
                () -> f.createResponseInfoFromRequestInfo(null, false));
    }
}
