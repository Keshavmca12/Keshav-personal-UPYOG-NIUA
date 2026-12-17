# Sonar exceptions (egov-idgen)

No intentional Sonar rule suppressions are required for production code after this cleanup.

`ResponseInfoFactory` derives `resMsgId` from the request `msgId` (`<msgId>_res`, or `_res` when `msgId` is blank) instead of the historical hard-coded value.