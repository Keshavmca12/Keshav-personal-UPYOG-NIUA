package org.egov.tenant.persistence.entity;

import lombok.Builder;
import lombok.Getter;
import org.egov.tenant.domain.model.TenantType;

import java.util.Date;

@Getter
@Builder
public class Tenant {

    /**
     * @deprecated use {@link TenantColumnNames} for JDBC column keys
     */
    @Deprecated
    public static final String ID = TenantColumnNames.id;
    @Deprecated
    public static final String CODE = TenantColumnNames.code;
    @Deprecated
    public static final String NAME = TenantColumnNames.name;
    @Deprecated
    public static final String DESCRIPTION = TenantColumnNames.description;
    @Deprecated
    public static final String LOGO_ID = TenantColumnNames.logoId;
    @Deprecated
    public static final String IMAGE_ID = TenantColumnNames.imageId;
    @Deprecated
    public static final String DOMAIN_URL = TenantColumnNames.domainUrl;
    @Deprecated
    public static final String TYPE = TenantColumnNames.type;
    @Deprecated
    public static final String CREATED_BY = TenantColumnNames.createdBy;
    @Deprecated
    public static final String CREATED_DATE = TenantColumnNames.createdDate;
    @Deprecated
    public static final String LAST_MODIFIED_BY = TenantColumnNames.lastModifiedBy;
    @Deprecated
    public static final String LAST_MODIFIED_DATE = TenantColumnNames.lastModifiedDate;
    @Deprecated
    public static final String TWITTER_URL = TenantColumnNames.twitterUrl;
    @Deprecated
    public static final String FACEBOOK_URL = TenantColumnNames.facebookUrl;
    @Deprecated
    public static final String EMAILID = TenantColumnNames.emailId;
    @Deprecated
    public static final String ADDRESS = TenantColumnNames.address;
    @Deprecated
    public static final String CONTACTNUMBER = TenantColumnNames.contactNumber;
    @Deprecated
    public static final String HELPLINENUMBER = TenantColumnNames.helplineNumber;

    private Long id;
    private String code;
    private String name;
    private String description;
    private String logoId;
    private String imageId;
    private String domainUrl;
    private TenantType type;
    private Long createdBy;
    private Date createdDate;
    private Long lastModifiedBy;
    private Date lastModifiedDate;
    private String twitterUrl;
    private String facebookUrl;
    private String emailId;
    private String address;
    private String contactNumber;
    private String helplineNumber;

    public org.egov.tenant.domain.model.Tenant toDomain() {
        return org.egov.tenant.domain.model.Tenant.builder()
                .id(id)
                .code(code)
                .name(name)
                .description(description)
                .imageId(imageId)
                .logoId(logoId)
                .domainUrl(domainUrl)
                .type(type.toString())
                .twitterUrl(twitterUrl)
                .facebookUrl(facebookUrl)
                .emailId(emailId)
                .address(address)
                .contactNumber(contactNumber)
                .helpLineNumber(helplineNumber)
                .build();
    }
}