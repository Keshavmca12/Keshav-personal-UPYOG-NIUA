package org.egov.infra.mdms.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.response.ResponseInfo;
import org.egov.common.utils.ResponseInfoUtil;
import org.egov.infra.mdms.model.Config;
import org.egov.infra.mdms.model.ConfigResponse;
import org.egov.infra.mdms.model.ConfigSearchCriteria;
import org.egov.infra.mdms.model.ConfigWorkflowRequest;
import org.egov.infra.mdms.config.ApplicationConfig;
import org.egov.infra.mdms.service.ConfigService;
import org.egov.infra.mdms.constants.ConfigConstants;
import org.egov.tracer.model.CustomException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Handles generic configuration endpoints.
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("${mdms.config.api.path:/v1/config}")
public class ConfigController {

    private final ConfigService configService;
    private final ApplicationConfig applicationConfig;

    /**
     * Creates a configuration draft or starts its approval workflow.
     *
     * @param request configuration request
     * @param servletRequest HTTP request used to preserve legacy response shape
     * @return configuration response
     */
    @PostMapping("/_create")
    public ResponseEntity<ConfigResponse> create(
            @Valid @RequestBody ConfigWorkflowRequest request) {
        Config response = configService.create(
                request.getConfig(),
                request.getRequestInfo(),
                request.getAction());

        return ResponseEntity.ok(configResponse(
                request.getRequestInfo(),
                response,
                "Config created successfully"));
    }

    /**
     * Updates a saved configuration draft.
     *
     * @param request configuration request
     * @param servletRequest HTTP request used to preserve legacy response shape
     * @return configuration response
     */
    @PostMapping("/_update")
    public ResponseEntity<ConfigResponse> update(
            @Valid @RequestBody ConfigWorkflowRequest request) {
        Config response = configService.update(
                request.getConfig(),
                request.getRequestInfo(),
                request.getAction());

        return ResponseEntity.ok(configResponse(request.getRequestInfo(), response, null));
    }

    /**
     * Searches configurations using scope, status and paging filters.
     *
     * @param request search criteria and request metadata
     * @param servletRequest HTTP request used to preserve legacy response shape
     * @return paged configuration results
     */
    @PostMapping("/_search")
    public ResponseEntity<ConfigResponse> search(
            @Valid @RequestBody ConfigWorkflowRequest request) {
        Config criteria = request.getConfig();
        if (criteria == null) {
            throw new CustomException(
                    ConfigConstants.CONFIG_SEARCH_CRITERIA_REQUIRED,
                    ConfigConstants.CONFIG_SEARCH_CRITERIA_REQUIRED_MESSAGE);
        }

        int offset = request.getOffset() == null
                ? applicationConfig.getConfigSearchDefaultOffset()
                : request.getOffset();
        int limit = request.getLimit() == null
                ? applicationConfig.getConfigSearchDefaultLimit()
                : request.getLimit();
        ConfigSearchCriteria searchCriteria = ConfigSearchCriteria.builder()
                .tenantId(criteria.getTenantId())
                .configType(criteria.getConfigType())
                .environment(criteria.getEnvironment())
                .themeType(criteria.getThemeType())
                .businessService(criteria.getBusinessService())
                .module(criteria.getModule())
                .status(criteria.getStatus())
                .isActive(criteria.getIsActive())
                .offset(offset)
                .limit(limit)
                .build();
        List<Config> response = configService.search(searchCriteria, request.getRequestInfo());

        return ResponseEntity.ok(ConfigResponse.builder()
                .responseInfo(responseInfo(request.getRequestInfo()))
                .configs(response)
                .build());
    }

    /**
     * Applies an approval, rejection or privileged deployment action.
     *
     * @param request action request
     * @param servletRequest HTTP request used to preserve legacy response shape
     * @return updated configuration
     */
    @PostMapping("/_action")
    public ResponseEntity<ConfigResponse> workflowUpdate(
            @Valid @RequestBody ConfigWorkflowRequest request) {
        Config response = configService.updateWorkflowStatus(
                request.getConfig(),
                request.getAction(),
                request.getRequestInfo());

        return ResponseEntity.ok(configResponse(request.getRequestInfo(), response, null));
    }

    private ConfigResponse configResponse(RequestInfo requestInfo, Config config, String status) {
        return ConfigResponse.builder()
                .responseInfo(responseInfo(requestInfo))
                .configs(List.of(config))
                .statusMessage(status)
                .config(config)
                .build();
    }

    private ResponseInfo responseInfo(RequestInfo requestInfo) {
        RequestInfo safeRequestInfo = requestInfo == null ? RequestInfo.builder().build() : requestInfo;
        return ResponseInfoUtil.createResponseInfoFromRequestInfo(safeRequestInfo, Boolean.TRUE);
    }

}
