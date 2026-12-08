package org.openmrs.testing.api.models.encounter_response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.openmrs.testing.api.models.BaseModel;
import org.openmrs.testing.api.models.patient_response.Link;
import org.openmrs.testing.api.models.patient_response.PatientResponse;

import java.util.List;

@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)

public class DiagnosesResponse extends BaseModel {
	private String uuid;
	private DiagnosisDetailsResponse diagnosis;
	private Object condition;
	private EncounterReferenceResponse encounter;
	private String certainty;
	private Integer rank;
	private boolean voided;
	private String display;
	private EncounterReferenceResponse patient;
	private String formFieldNamespace;
	private String formFieldPath;
	private List<Link> links;
	private String resourceVersion;

	@Data
	@NoArgsConstructor
	@JsonIgnoreProperties(ignoreUnknown = true)
	public static class DiagnosisDetailsResponse {
		private String nonCoded;
	}
}
