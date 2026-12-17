package org.egov.infra.indexer.web.contract;


import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class APIDetails {
	
	@NotNull
	@JsonProperty("uri")
	private String uri;
	
	@JsonProperty("request")
	private Object request;
	
	@JsonProperty("tenantIdForOpenSearch")
	private String tenantIdForOpenSearch;

	@JsonProperty("customQueryParam")
	private String customQueryParam;
	
	@NotNull
	@JsonProperty("paginationDetails")
	private PaginationDetails paginationDetails;
	
	@NotNull
	@JsonProperty("responseJsonPath")
	private String responseJsonPath;

}
