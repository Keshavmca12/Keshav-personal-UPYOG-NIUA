package org.egov.user.persistence.repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class FileStoreRepositoryUnitTest {
  @Mock RestTemplate rest; FileStoreRepository repo;
  @BeforeEach void setUp(){repo=new FileStoreRepository();ReflectionTestUtils.setField(repo,"restTemplate",rest);ReflectionTestUtils.setField(repo,"fileStoreHost","http://f");ReflectionTestUtils.setField(repo,"fileStorePath","/u");}
  @Test void urls() throws Exception {Map<String,String> m=new HashMap<>();m.put("k","v");when(rest.getForObject(contains("fileStoreIds="),eq(Map.class))).thenReturn(m,new HashMap<>(),null);assertEquals("v",repo.getUrlByFileStoreId("pb.a",List.of("k")).get("k"));assertNull(repo.getUrlByFileStoreId("d",List.of("k")));assertNull(repo.getUrlByFileStoreId("d",List.of("k")));when(rest.getForObject(anyString(),eq(Map.class))).thenThrow(HttpClientErrorException.create(HttpStatus.BAD_REQUEST,"b",null,"e".getBytes(),StandardCharsets.UTF_8));assertThrows(RuntimeException.class,()->repo.getUrlByFileStoreId("d",List.of("k")));}
}
