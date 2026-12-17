package org.egov.infra.indexer.custom.pgr;

import jakarta.validation.constraints.NotNull;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Address {

	@JsonProperty("uuid")
	private String uuid;

	@JsonProperty("houseNoAndStreetName")
	private String houseNoAndStreetName;

	@NotNull
	@JsonProperty("mohalla")
	private String mohalla;
	
	@JsonProperty("locality")
	private String locality;

	@NotNull
	@JsonProperty("city")
	private String city;

	@JsonProperty("latitude")
	private Double latitude;

	@JsonProperty("longitude")
	private Double longitude;

	@JsonProperty("landmark")
	private String landmark;
	
	@JsonProperty("tenantId")
	private String tenantId;
	
	@JsonProperty("auditDetails")
	private AuditDetails auditDetails;

}
