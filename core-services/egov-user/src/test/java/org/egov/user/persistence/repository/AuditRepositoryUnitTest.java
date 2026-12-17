package org.egov.user.persistence.repository;
import org.egov.user.domain.model.User;
import org.egov.user.domain.model.enums.BloodGroup;
import org.egov.user.domain.model.enums.Gender;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class AuditRepositoryUnitTest {
  @Mock NamedParameterJdbcTemplate n; @Mock JdbcTemplate j; AuditRepository repo;
  @BeforeEach void s(){repo=new AuditRepository(n,j);} 
  @Test void audit(){for (Gender g : Gender.values()){repo.auditUser(User.builder().id(1L).uuid("u").username("u").tenantId("pb").gender(g).password("p").photo(g==Gender.FEMALE?"http://x":"local").mobileNumber("9").build(),1L,"a");}
  ArgumentCaptor<Map<String,Object>> c=ArgumentCaptor.forClass(Map.class);verify(n, times(Gender.values().length)).update(eq(AuditRepository.INSERT_AUDIT_DETAILS),c.capture());}

  @Test void audit_nullGenderEmptyPasswordAndInvalidEnum() {
    User user = User.builder().id(2L).uuid("u2").username("u").tenantId("pb").password("").photo("local").build();
    repo.auditUser(user, 2L, "auditor");
    ArgumentCaptor<Map<String, Object>> cap = ArgumentCaptor.forClass(Map.class);
    verify(n).update(eq(AuditRepository.INSERT_AUDIT_DETAILS), cap.capture());
    assertEquals("", cap.getValue().get("password"));
    assertEquals("", cap.getValue().get("photo"));
    assertEquals(0, cap.getValue().get("gender"));
    Map<String, Object> enumMap = new java.util.HashMap<>();
    ReflectionTestUtils.invokeMethod(AuditRepository.class, "putEnumAsString", enumMap, "bloodgroup",
            BloodGroup.A_POSITIVE, new BloodGroup[] {BloodGroup.B_POSITIVE});
    assertEquals("", enumMap.get("bloodgroup"));
    User httpPhoto = User.builder().id(3L).uuid("u3").username("u").tenantId("pb").password("p").photo("https://cdn/x").build();
    repo.auditUser(httpPhoto, 3L, "auditor");
    User localPhoto = User.builder().id(4L).uuid("u4").username("u").tenantId("pb").password("p").photo("local").build();
    repo.auditUser(localPhoto, 4L, "auditor");
  }
}
