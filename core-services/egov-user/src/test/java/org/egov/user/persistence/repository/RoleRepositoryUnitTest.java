package org.egov.user.persistence.repository;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.egov.tracer.model.CustomException;
import org.egov.user.domain.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class RoleRepositoryUnitTest {
  @Mock NamedParameterJdbcTemplate jdbc; @Mock RestTemplate rest; @Mock ObjectMapper mapper;
  RoleRepository repo; ObjectMapper real=new ObjectMapper();
  @BeforeEach void init(){repo=new RoleRepository(jdbc,rest,mapper);ReflectionTestUtils.setField(repo,"host","http://m");ReflectionTestUtils.setField(repo,"path","/p");ReflectionTestUtils.setField(repo,"roleFilter","$code");ReflectionTestUtils.setField(repo,"roleMasterName","Role");ReflectionTestUtils.setField(repo,"roleModuleName","M");}
  @Test void all() throws Exception{when(jdbc.query(anyString(),anyMap(),any(RowMapper.class))).thenReturn(Collections.emptyList(),List.of(Role.builder().code("E").build()));assertTrue(repo.getUserRoles(1L,"pb").isEmpty());assertEquals("E",repo.findByTenantIdAndCode("pb","E").getCode());JsonNode node=real.readTree("{\"Role\":[{\"code\":\"CITIZEN\"}]}");when(rest.postForObject(anyString(),any(),eq(JsonNode.class))).thenReturn(node);when(mapper.treeToValue(any(JsonNode.class),eq(Role.class))).thenReturn(Role.builder().code("CITIZEN").build());assertEquals(1,repo.findRolesByCode(Set.of("CITIZEN"),"pb").size());when(mapper.treeToValue(any(JsonNode.class),eq(Role.class))).thenThrow(new JsonParseException(null,"x"));assertThrows(CustomException.class,()->repo.findRolesByCode(Set.of("CITIZEN"),"pb"));}

  @Test void getUserRoles_resolvesRoleIdsFromMdmsJoin() {
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLES_BY_ID_TENANTID), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of(Role.builder().id(10L).tenantId("pb").build()));
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLES_BY_ROLEIDS), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of(Role.builder().code("CITIZEN").tenantId("pb").build()));
    assertEquals("CITIZEN", repo.getUserRoles(5L, "pb").get(0).getCode());
  }

  @Test void findRolesByCode_multipleCodesAndNullResponse() throws Exception {
    JsonNode node = real.readTree("{\"Role\":[{\"code\":\"A\"},{\"code\":\"B\"}]}");
    when(rest.postForObject(anyString(), any(), eq(JsonNode.class))).thenReturn(node);
    when(mapper.treeToValue(any(JsonNode.class), eq(Role.class)))
        .thenReturn(Role.builder().code("A").build(), Role.builder().code("B").build());
    assertEquals(2, repo.findRolesByCode(Set.of("A", "B"), "pb").size());
    when(rest.postForObject(anyString(), any(), eq(JsonNode.class))).thenReturn(real.readTree("{}"));
    assertTrue(repo.findRolesByCode(Set.of("X"), "pb").isEmpty());
    when(rest.postForObject(anyString(), any(), eq(JsonNode.class))).thenReturn(real.readTree("{\"Role\":{\"code\":\"X\"}}"));
    assertTrue(repo.findRolesByCode(Set.of("Y"), "pb").isEmpty());
  }

  @Test void getUserRoles_skipsNullRoleId() {
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLES_BY_ID_TENANTID), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of(Role.builder().id(null).tenantId("pb").build()));
    assertTrue(repo.getUserRoles(7L, "pb").isEmpty());
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLES_BY_ID_TENANTID), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of(Role.builder().id(1L).tenantId("pb").build()));
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLES_BY_ROLEIDS), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of());
    assertTrue(repo.getUserRoles(7L, "pb").isEmpty());
  }

  @Test void findByTenantIdAndCode_emptyList() {
    when(jdbc.query(eq(org.egov.user.repository.builder.RoleQueryBuilder.GET_ROLE_BYTENANT_ANDCODE), anyMap(), any(RowMapper.class)))
        .thenReturn(List.of());
    assertNull(repo.findByTenantIdAndCode("pb", "NONE"));
  }
}
