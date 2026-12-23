package org.openmrs.testing.common.extensions;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ParameterContext;
import org.junit.jupiter.api.extension.ParameterResolver;
import org.openmrs.testing.api.TestEntityManager;
import org.openmrs.testing.api.models.appointment_request.CreateAppointmentRequest;
import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.requests.steps.AppointmentSteps;
import org.openmrs.testing.storage.SessionStorage;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.openmrs.testing.api.constants.AppointmentConstants.DEFAULT_DURATION_MINUTES;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CANCELLED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_CHECKED_IN;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_COMPLETED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_MISSED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_REQUESTED;
import static org.openmrs.testing.api.constants.AppointmentConstants.STATUS_SCHEDULED;

public class StatusFilterSessionExtension implements
        BeforeTestExecutionCallback, AfterEachCallback, ParameterResolver {

    private static final ExtensionContext.Namespace NAMESPACE =
            ExtensionContext.Namespace.create(StatusFilterSessionExtension.class);

    private static final Object APPOINTMENTS_KEY = new Object();

    private static final String APPOINTMENT_COMMENT = "C-10.1 status filter";

    private static final String PATIENT_COUNT_ERROR =
            "Для @StatusFilterSession нужен @PatientSession(6)";

    public static final List<String> STATUSES = List.of(
            STATUS_SCHEDULED,
            STATUS_REQUESTED,
            STATUS_CHECKED_IN,
            STATUS_COMPLETED,
            STATUS_CANCELLED,
            STATUS_MISSED
    );

    @Override
    public void beforeTestExecution(ExtensionContext context) {
        List<AppointmentResponse> appointments = new ArrayList<>();
        context.getStore(NAMESPACE).put(APPOINTMENTS_KEY, appointments);

        List<PatientResponse> patients = SessionStorage.getPatients();

        if (patients.size() != STATUSES.size()) {
            throw new IllegalStateException(PATIENT_COUNT_ERROR);
        }

        var specification = ((RequestSpecificationProvider)
                context.getRequiredTestInstance()).getRequestSpecification();

        createAppointments(
                new TestEntityManager(specification),
                new AppointmentSteps(specification),
                patients,
                appointments
        );
    }

    @Override
    public boolean supportsParameter(
            ParameterContext parameter,
            ExtensionContext context
    ) {
        Type type = parameter.getParameter().getParameterizedType();

        return type instanceof ParameterizedType listType
                && listType.getRawType() == List.class
                && listType.getActualTypeArguments()[0] == AppointmentResponse.class;
    }

    @Override
    public Object resolveParameter(ParameterContext parameter, ExtensionContext context) {
        return List.copyOf(getAppointments(context));
    }

    @Override
    public void afterEach(ExtensionContext context) {
        List<AppointmentResponse> appointments = getAppointments(context);

        if (appointments == null) {
            return;
        }

        var specification = ((RequestSpecificationProvider)
                context.getRequiredTestInstance()).getRequestSpecification();

        AppointmentSteps steps = new AppointmentSteps(specification);

        assertAll(appointments.stream().map(appointment ->
                () -> cancelAppointment(steps, appointment.getUuid())));
    }

    private void createAppointments(
            TestEntityManager setup,
            AppointmentSteps steps,
            List<PatientResponse> patients,
            List<AppointmentResponse> appointments
    ) {
        LocalDate date = LocalDate.now(ZoneOffset.UTC).plusDays(3);

        for (int i = 0; i < patients.size(); i++) {
            String targetStatus = STATUSES.get(i);
            String initialStatus = STATUS_REQUESTED.equals(targetStatus)
                    ? STATUS_REQUESTED
                    : STATUS_SCHEDULED;

            OffsetDateTime start = date.atTime(8, 0)
                    .atOffset(ZoneOffset.UTC).plusHours(i);

            CreateAppointmentRequest request = prepareRequest(
                    setup, patients.get(i).getUuid(), start, initialStatus);

            AppointmentResponse appointment = steps.createAppointment(request);
            appointments.add(appointment);

            if (!initialStatus.equals(targetStatus)) {
                steps.changeAppointmentStatus(appointment.getUuid(), targetStatus);
            }

            AppointmentResponse saved = steps.getAppointment(appointment.getUuid());
            assertThat(saved.getStatus()).isEqualTo(targetStatus);
            appointments.set(i, saved);
        }
    }

    private CreateAppointmentRequest prepareRequest(
            TestEntityManager setup,
            String patientUuid,
            OffsetDateTime start,
            String initialStatus
    ) {
        CreateAppointmentRequest request =
                setup.prepareScheduledAppointmentRequest(patientUuid, APPOINTMENT_COMMENT);

        request.setStartDateTime(start.toString());
        request.setEndDateTime(start.plusMinutes(DEFAULT_DURATION_MINUTES).toString());
        request.setStatus(initialStatus);

        return request;
    }


    private void cancelAppointment(AppointmentSteps steps, String uuid) {
        String status = steps.getAppointment(uuid).getStatus();

        if (STATUS_CANCELLED.equals(status)) {
            return;
        }

        if (STATUS_COMPLETED.equals(status) || STATUS_MISSED.equals(status)) {
            steps.undoLastStatusChange(uuid);
        }

        steps.cancelAppointment(uuid);
        assertThat(steps.getAppointment(uuid).getStatus()).isEqualTo(STATUS_CANCELLED);
    }

    @SuppressWarnings("unchecked")
    private List<AppointmentResponse> getAppointments(ExtensionContext context) {
        return (List<AppointmentResponse>) context.getStore(NAMESPACE).get(APPOINTMENTS_KEY);
    }
}
