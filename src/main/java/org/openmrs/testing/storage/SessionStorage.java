package org.openmrs.testing.storage;

import org.openmrs.testing.api.models.appointment_response.AppointmentResponse;
import org.openmrs.testing.api.models.patient_response.PatientResponse;
import org.openmrs.testing.api.models.visit_response.VisitResponse;
import org.openmrs.testing.api.requests.steps.UserSteps.TestUser;

import java.util.List;
import java.util.ArrayList;

public class SessionStorage {
    private static final ThreadLocal<List<PatientResponse>> PATIENTS =
            ThreadLocal.withInitial(ArrayList::new);

    private static final ThreadLocal<List<AppointmentResponse>> APPOINTMENTS =
            ThreadLocal.withInitial(ArrayList::new);

    private static final ThreadLocal<List<VisitResponse>> VISITS =
            ThreadLocal.withInitial(ArrayList::new);

    private static final ThreadLocal<List<TestUser>> USERS =
            ThreadLocal.withInitial(ArrayList::new);

    private SessionStorage() {
    }

    // =========================PATIENTS================================

    public static void add(PatientResponse patient) {
        PATIENTS.get().add(patient);
    }


    /**
     * Нумерация пациентов начинается с 1.
     */
    public static PatientResponse getPatient(int number) {
        List<PatientResponse> patients = PATIENTS.get();

        if (number < 1 || number > patients.size()) {
            throw new IllegalStateException(
                    "Пациент №" + number + " не найден. Создано пациентов: "
                            + patients.size()
            );
        }

        return patients.get(number - 1);
    }

    public static PatientResponse getPatient() {
        return getPatient(1);
    }

    public static List<PatientResponse> getPatients() {
        return List.copyOf(PATIENTS.get());
    }

    public static void clearPatients() {
        PATIENTS.remove();
    }

    // =========================APPOINTMENTS================================


    public static void add(AppointmentResponse appointment) {
        APPOINTMENTS.get().add(appointment);
    }

    /**
     * Нумерация встреч начинается с 1.
     */
    public static AppointmentResponse getAppointment(int number) {
        List<AppointmentResponse> appointments = APPOINTMENTS.get();

        if (number < 1 || number > appointments.size()) {
            throw new IllegalStateException(
                    "Встреча №" + number + " не найдена. Создано встреч: "
                            + appointments.size()
            );
        }

        return appointments.get(number - 1);
    }

    public static AppointmentResponse getAppointment() {
        return getAppointment(1);
    }

    public static List<AppointmentResponse> getAppointments() {
        return List.copyOf(APPOINTMENTS.get());
    }

    public static void clearAppointments() {
        APPOINTMENTS.remove();
    }

    // =========================VISITS================================

    public static void add(VisitResponse visit) {
        VISITS.get().add(visit);
    }

    /**
     * Нумерация визитов начинается с 1.
     */
    public static VisitResponse getVisit(int number) {
        List<VisitResponse> visits = VISITS.get();

        if (number < 1 || number > visits.size()) {
            throw new IllegalStateException(
                    "Визит №" + number + " не найден. Создано визитов: "
                            + visits.size()
            );
        }

        return visits.get(number - 1);
    }

    public static VisitResponse getVisit() {
        return getVisit(1);
    }

    public static List<VisitResponse> getVisits() {
        return List.copyOf(VISITS.get());
    }

    public static void clearVisits() {
        VISITS.remove();
    }

    // =========================USERS================================

    public static void add(TestUser user) {
        USERS.get().add(user);
    }

    /**
     * Нумерация пользователей начинается с 1.
     */
    public static TestUser getUser(int number) {
        List<TestUser> users = USERS.get();

        if (number < 1 || number > users.size()) {
            throw new IllegalStateException(
                    "Пользователь №" + number + " не найден. Создано пользователей: "
                            + users.size()
            );
        }

        return users.get(number - 1);
    }

    public static TestUser getUser() {
        return getUser(1);
    }

    public static List<TestUser> getUsers() {
        return List.copyOf(USERS.get());
    }

    public static void clearUsers() {
        USERS.remove();
    }




    // =========================================================

    public static void clear() {
        clearPatients();
        clearAppointments();
        clearVisits();
        clearUsers();
    }


}
