package org.egov.access.domain.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class Action {

	private Long id;

	@Size(max = 100)
	private String name;

	@Size(max = 100)
	private String url;

	@Size(max = 100)
	private String displayName;
	private Integer orderNumber;

	@Size(max = 100)
	private String queryParams;

	@Size(max = 50)
	private String parentModule;
	private boolean enabled;

	@Size(max = 50)
	private String serviceCode;

	@Size(max = 50)
	private String tenantId;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss", timezone = "UTC")
	private Instant createdDate;

	private Long createdBy;

	@JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy HH:mm:ss", timezone = "UTC")
	private Instant lastModifiedDate;

	private Long lastModifiedBy;

	private String path;
	
	private String navigationURL;
	private String leftIcon;
	private String rightIcon;

}
