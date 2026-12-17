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
public class PaginationDetails {
	
	@NotNull
	@JsonProperty("offsetKey")
	private String offsetKey;
	
	@NotNull
	@JsonProperty("sizeKey")
	private String sizeKey;
	
	@NotNull
	@JsonProperty("maxPageSize")
	private Integer maxPageSize;

	@JsonProperty("startingOffset")
	public Integer startingOffset = 0;

	@JsonProperty("maxRecords")
	public Integer maxRecords = 0;
}
