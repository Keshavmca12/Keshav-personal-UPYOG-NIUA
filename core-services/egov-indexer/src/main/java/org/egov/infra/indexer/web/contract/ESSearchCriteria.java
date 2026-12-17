package org.egov.infra.indexer.web.contract;

import java.util.List;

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
public class ESSearchCriteria {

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
	@JsonProperty("id")
	private String id;
	
	@JsonProperty("fields")
	private List<String> fields;
	
}
