package org.egov.wf.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.User;
import org.egov.tracer.model.CustomException;
import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.repository.ServiceRequestRepository;
import org.egov.wf.web.models.user.UserDetailResponse;
import org.egov.wf.web.models.user.UserSearchRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.ObjectMapper;

class UserServiceFullCoverageTest {

    private WorkflowConfig config;
    private ServiceRequestRepository repository;
    private ObjectMapper objectMapper;
    private UserService userService;

    @BeforeEach
    void setUp() {
        config = mock(WorkflowConfig.class);
        repository = mock(ServiceRequestRepository.class);
        objectMapper = mock(ObjectMapper.class);
        when(config.getUserHost()).thenReturn("http://user");
        when(config.getUserSearchEndpoint()).thenReturn("/user/_search");
        userService = new UserService(config, repository, objectMapper);
    }

    @Test
    void searchUserBuildsUuidMap() {
        stubUserDetailResponse("u1");
        Map<String, User> users = userService.searchUser(new RequestInfo(), List.of("u1"));
        assertEquals("u1", users.get("u1").getUuid());
    }

    @Test
    void searchUserThrowsWhenNoUsersReturned() {
        when(repository.fetchResult(any(), any())).thenReturn(userApiResponse(List.of()));
        when(objectMapper.convertValue(any(), eq(UserDetailResponse.class)))
                .thenReturn(UserDetailResponse.builder().user(List.of()).build());
        assertThrows(CustomException.class,
                () -> userService.searchUser(new RequestInfo(), List.of("missing")));
    }

    @Test
    void searchUserUuidsBasedOnRoleCodesReturnsUuids() {
        stubUserDetailResponse("u2");
        UserSearchRequest request = new UserSearchRequest();
        request.setRoleCodes(List.of("EMP"));
        List<String> uuids = userService.searchUserUuidsBasedOnRoleCodes(request);
        assertEquals(List.of("u2"), uuids);
    }

    @Test
    void searchUserUuidsBasedOnRoleCodesThrowsWhenEmpty() {
        when(repository.fetchResult(any(), any())).thenReturn(userApiResponse(userRows("x")));
        when(objectMapper.convertValue(any(), eq(UserDetailResponse.class)))
                .thenReturn(UserDetailResponse.builder().user(List.of()).build());
        UserSearchRequest request = new UserSearchRequest();
        request.setRoleCodes(List.of("EMP"));
        assertThrows(CustomException.class, () -> userService.searchUserUuidsBasedOnRoleCodes(request));
    }

    @Test
    void userCallWrapsIllegalArgumentFromMapper() {
        when(repository.fetchResult(any(), any())).thenReturn(userApiResponse(userRows("u4")));
        when(objectMapper.convertValue(any(), eq(UserDetailResponse.class)))
                .thenThrow(new IllegalArgumentException("bad"));
        assertThrows(CustomException.class,
                () -> userService.searchUser(new RequestInfo(), List.of("u4")));
    }

    @Test
    void parseResponseAndDateParsingViaReflection() throws Exception {
        UserService service = new UserService(config, repository, new ObjectMapper());
        Method parseResponse = UserService.class.getDeclaredMethod("parseResponse", LinkedHashMap.class, String.class);
        parseResponse.setAccessible(true);

        LinkedHashMap<String, Object> response = userApiResponse(userRows("u5"));
        parseResponse.invoke(service, response, "yyyy-MM-dd");

        Method dateTolong = UserService.class.getDeclaredMethod("dateTolong", String.class, String.class);
        dateTolong.setAccessible(true);
        Long parsed = (Long) dateTolong.invoke(service, "01-01-2020 10:00:00", "dd-MM-yyyy HH:mm:ss");
        assertNotNull(parsed);

        assertThrows(InvocationTargetException.class,
                () -> dateTolong.invoke(service, "not-a-date", "dd-MM-yyyy HH:mm:ss"));
    }

    private void stubUserDetailResponse(String uuid) {
        when(repository.fetchResult(any(), any())).thenReturn(userApiResponse(userRows(uuid)));
        User user = new User();
        user.setUuid(uuid);
        when(objectMapper.convertValue(any(), eq(UserDetailResponse.class)))
                .thenReturn(UserDetailResponse.builder().user(List.of(user)).build());
    }

    private static LinkedHashMap<String, Object> userApiResponse(List<LinkedHashMap<String, Object>> users) {
        LinkedHashMap<String, Object> response = new LinkedHashMap<>();
        response.put("user", new ArrayList<>(users));
        return response;
    }

    private static List<LinkedHashMap<String, Object>> userRows(String uuid) {
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("uuid", uuid);
        row.put("createdDate", "01-01-2020 10:00:00");
        row.put("lastModifiedDate", "02-01-2020 10:00:00");
        row.put("dob", "2000-01-01");
        row.put("pwdExpiryDate", "03-01-2020 10:00:00");
        return List.of(row);
    }
}