package org.egov.user.persistence.repository;
import org.egov.common.contract.request.RequestInfo;
import org.egov.user.persistence.dto.ActionResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestTemplate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class ActionRestRepositoryUnitTest {
  @Mock RestTemplate rest; ActionRestRepository repo;
  @BeforeEach void setUp(){repo=new ActionRestRepository(rest,"http://h","/a");ReflectionTestUtils.setField(repo,"actionFile","f");}
  @Test void actions(){when(rest.postForObject(any(),any(),eq(ActionResponse.class))).thenReturn(new ActionResponse(List.of(org.egov.user.persistence.dto.Action.builder().name("x").build())));assertEquals(1,repo.getActionByRoleCodes(List.of("R"),"pb",RequestInfo.builder().apiId("a").build()).size());when(rest.postForObject(any(),any(),eq(ActionResponse.class))).thenReturn(null);assertThrows(IllegalStateException.class,()->repo.getActionByRoleCodes(List.of("R"),"pb",null));}
}
