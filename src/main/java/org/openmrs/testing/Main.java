package org.openmrs.testing;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.openmrs.testing.api.models.patient_request.PatientRequest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException {

        // Verify deserialization: JSON -> Java object

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

        String json = Files.readString(Path.of("src/main/resources/patient.json"));
        PatientRequest patient = mapper.readValue(json, new TypeReference<>() {});
        System.out.println(patient);
    }
}
