package org.egov.user.persistence.repository;
import com.fasterxml.jackson.core.JsonProcessingException;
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
  @Test void all() throws Exception{when(jdbc.query(anyString(),anyMap(),any(RowMapper.class))).thenReturn(Collections.emptyList(),List.of(Role.builder().code("E").build()));assertTrue(repo.getUserRoles(1L,"pb").isEmpty());assertEquals("E",repo.findByTenantIdAndCode("pb","E").getCode());JsonNode node=real.readTree("{\"Role\":[{\"code\":\"CITIZEN\"}]}");when(rest.postForObject(anyString(),any(),eq(JsonNode.class))).thenReturn(node);when(mapper.treeToValue(any(JsonNode.class),eq(Role.class))).thenReturn(Role.builder().code("CITIZEN").build());assertEquals(1,repo.findRolesByCode(Set.of("CITIZEN"),"pb").size());when(mapper.treeToValue(any(JsonNode.class),eq(Role.class))).thenThrow(new JsonProcessingException("x"){});assertThrows(CustomException.class,()->repo.findRolesByCode(Set.of("CITIZEN"),"pb"));}
}
