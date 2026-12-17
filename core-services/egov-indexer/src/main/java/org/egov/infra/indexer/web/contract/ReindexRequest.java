package org.egov.infra.indexer.web.contract;


import jakarta.validation.constraints.NotNull;
import org.egov.common.contract.request.RequestInfo;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ReindexRequest {

	@NotNull
	@JsonProperty("RequestInfo")
	private RequestInfo requestInfo;
	
	@NotNull
	@JsonProperty("index")
	private String index;
	
	@NotNull
	@JsonProperty("type")
	private String type;
	
	@NotNull
	@JsonProperty("reindexTopic")
	private String reindexTopic;
	
	@NotNull
	@JsonProperty("tenantId")
	private String tenantId;
	
	@JsonProperty("batchSize")
	private Integer batchSize;
	
	private String jobId;
	
	private Long startTime;
	
	private Integer totalRecords;
	
}


