package org.egov.infra.mdms.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Filters and paging parameters for configuration search.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigSearchCriteria {

    private String tenantId;
    private String configType;
    private String environment;
    private String themeType;
    private String businessService;
    private String module;
    private String status;
    private Boolean isActive;
    private int offset;
    private int limit;
}