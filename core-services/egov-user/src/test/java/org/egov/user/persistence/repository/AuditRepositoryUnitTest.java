package org.egov.user.persistence.repository;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.Gender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AuditRepositoryUnitTest {
  @Mock NamedParameterJdbcTemplate n; @Mock JdbcTemplate j; AuditRepository repo;
  @BeforeEach void s(){repo=new AuditRepository(n,j);} 
  @Test void audit(){repo.auditUser(User.builder().id(1L).uuid("u").username("u").tenantId("pb").gender(Gender.MALE).password("").photo("http://x").build(),1L,"a");
  ArgumentCaptor<Map<String,Object>> c=ArgumentCaptor.forClass(Map.class);verify(n).update(eq(AuditRepository.INSERT_AUDIT_DETAILS),c.capture());}
}
