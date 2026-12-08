package com.mediconnect;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.KeycloakAdmin;
import com.mediconnect.account.Role;
import com.mediconnect.account.UserRepository;
import com.mediconnect.config.DemoData;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** The same rules as frontend/src/mock/server.test.ts, against the real API on the demo data. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiBusinessRulesTest {

	@Autowired
	MockMvc mvc;
	@Autowired
	DemoData demo;
	@Autowired
	UserRepository users;
	@Autowired
	com.mediconnect.notification.NotificationRepository notificationRepository;
	@MockitoBean
	KeycloakAdmin keycloak;

	@BeforeEach
	void reset() {
		demo.reset();
	}

	static RequestPostProcessor as(String id, Role role) {
		return jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
	}

	static final RequestPostProcessor PATIENT = as("p1", Role.PATIENT);
	static final RequestPostProcessor OTHER_PATIENT = as("p2", Role.PATIENT);
	static final RequestPostProcessor DOCTOR = as("d1", Role.DOCTOR);
	static final RequestPostProcessor DONOR = as("n1", Role.DONOR);
	static final RequestPostProcessor ADMIN = as("a1", Role.HOSPITAL_ADMIN);

	static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder req, String body) {
		return req.contentType(MediaType.APPLICATION_JSON).content(body);
	}

	String firstSlot(String doctorId) throws Exception {
		String tomorrow = LocalDate.now(ZoneId.of("Asia/Dhaka")).plusDays(1).toString();
		String body = mvc.perform(get("/doctors/{id}/slots", doctorId).param("date", tomorrow).with(PATIENT)).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		List<String> slots = JsonPath.read(body, "$");
		return slots.get(0);
	}

	@Test
	void preventsDoubleBookingOfADoctor() throws Exception {
		String body = "{\"doctorId\":\"d3\",\"dateTime\":\"" + firstSlot("d3") + "\",\"type\":\"IN_PERSON\",\"reason\":\"Knee pain\"}";
		mvc.perform(json(post("/appointments"), body).with(PATIENT)).andExpect(status().isOk()).andExpect(jsonPath("$.status", is("BOOKED")));
		mvc.perform(json(post("/appointments"), body).with(OTHER_PATIENT)).andExpect(status().isConflict());
	}

	@Test
	void booksOnlyOfferedFutureTimesWithApprovedDoctors() throws Exception {
		String slot = firstSlot("d3");
		String odd = slot.replace(":00:00Z", ":17:00Z");
		mvc.perform(json(post("/appointments"), "{\"doctorId\":\"d3\",\"dateTime\":\"" + odd + "\",\"type\":\"IN_PERSON\",\"reason\":\"Knee\"}").with(PATIENT))
			.andExpect(status().isBadRequest());
		mvc.perform(json(post("/appointments"), "{\"doctorId\":\"d3\",\"dateTime\":\"2020-01-01T03:00:00Z\",\"type\":\"IN_PERSON\",\"reason\":\"Knee\"}").with(PATIENT))
			.andExpect(status().isBadRequest());
		mvc.perform(json(post("/appointments"), "{\"doctorId\":\"d5\",\"dateTime\":\"" + slot + "\",\"type\":\"IN_PERSON\",\"reason\":\"Knee\"}").with(PATIENT))
			.andExpect(status().isNotFound());
	}

	@Test
	void searchesApprovedDoctorsByNameSpecialtyOrDepartment() throws Exception {
		mvc.perform(get("/doctors").with(PATIENT)).andExpect(status().isOk()).andExpect(jsonPath("$.length()", is(4)));
		mvc.perform(get("/doctors").param("q", "ortho").with(PATIENT)).andExpect(jsonPath("$[*].id", is(List.of("d3"))));
		mvc.perform(get("/doctors").param("q", "neuro").with(PATIENT)).andExpect(jsonPath("$.length()", is(0)));
	}

	@Test
	void onlineBookingGetsAMeetingLink() throws Exception {
		mvc.perform(json(post("/appointments"), "{\"doctorId\":\"d2\",\"dateTime\":\"" + firstSlot("d2") + "\",\"type\":\"ONLINE\",\"reason\":\"Stress\"}").with(PATIENT))
			.andExpect(status().isOk()).andExpect(jsonPath("$.type", is("ONLINE"))).andExpect(jsonPath("$.meetingLink", containsString("meet.jit.si")));
	}

	@Test
	void hospitalAdminListsOnlyTheirHospitalBillsAndBloodRequests() throws Exception {
		users.save(new com.mediconnect.account.HospitalAdmin("a2", "Second Admin", "second-admin@example.test", "h2"));
		var second = as("a2", Role.HOSPITAL_ADMIN);
		mvc.perform(get("/bills").with(second)).andExpect(status().isOk())
			.andExpect(jsonPath("$.length()", is(0)));
		mvc.perform(get("/blood-requests").with(second)).andExpect(status().isOk())
			.andExpect(jsonPath("$.length()", is(0)));
		mvc.perform(get("/admin/summary").with(second)).andExpect(status().isOk())
			.andExpect(jsonPath("$.openBloodRequests", is(0)));
	}

	@Test
	void buildsTheAdminSummaryFromTheStoredData() throws Exception {
		mvc.perform(get("/admin/summary").with(ADMIN)).andExpect(status().isOk())
			.andExpect(jsonPath("$.revenuePaid", is(1000.0)))
			.andExpect(jsonPath("$.revenueUnpaid", is(1600.0)))
			.andExpect(jsonPath("$.referrals.PENDING", is(1)))
			.andExpect(jsonPath("$.referrals.ACCEPTED", is(0)))
			.andExpect(jsonPath("$.pendingDoctors", is(1)))
			.andExpect(jsonPath("$.appointmentsByWeek.length()", is(4)));
		String body = mvc.perform(get("/admin/summary").with(ADMIN)).andReturn().getResponse().getContentAsString();
		List<Integer> counts = JsonPath.read(body, "$.appointmentsByWeek[*].count");
		org.junit.jupiter.api.Assertions.assertEquals(5, counts.stream().mapToInt(Integer::intValue).sum());
	}

	@Test
	void keepsADoctorWithBookedAppointments() throws Exception {
		mvc.perform(delete("/admin/doctors/d1").with(ADMIN)).andExpect(status().isConflict());
		mvc.perform(delete("/admin/doctors/d3").with(ADMIN)).andExpect(status().isOk());
		mvc.perform(get("/admin/doctors").with(ADMIN)).andExpect(jsonPath("$[*].id", not(hasItem("d3"))));
		verify(keycloak).revokeRole("d3", Role.DOCTOR);
	}

	@Test
	void approvingADoctorGrantsTheKeycloakRole() throws Exception {
		mvc.perform(post("/admin/doctors/d5/approve").with(ADMIN)).andExpect(status().isOk()).andExpect(jsonPath("$.status", is("APPROVED")));
		verify(keycloak).grantRole("d5", Role.DOCTOR);
	}

	@Test
	void deploymentHealthCheckWorksWithoutAnAccessToken() throws Exception {
		mvc.perform(get("/health")).andExpect(status().isOk())
			.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("ok"));
	}

	@Test
	void blocksOtherRolesFromAdminEndpointsAndAnonymousCallers() throws Exception {
		mvc.perform(get("/admin/doctors").with(DONOR)).andExpect(status().isForbidden());
		mvc.perform(get("/appointments")).andExpect(status().isUnauthorized());
	}

	@Test
	void anUnprovisionedAdminHasNoAdminPortalAccess() throws Exception {
		mvc.perform(get("/admin/doctors").with(as("unprovisioned", Role.HOSPITAL_ADMIN)))
			.andExpect(status().isForbidden());
	}

	@Test
	void anAdminWithoutAnAssignedHospitalHasNoHospitalAccess() throws Exception {
		users.save(new com.mediconnect.account.HospitalAdmin("unassigned", "Unassigned Admin", "unassigned@example.test", null));
		var admin = as("unassigned", Role.HOSPITAL_ADMIN);
		mvc.perform(get("/bills").with(admin)).andExpect(status().isForbidden());
		mvc.perform(get("/blood-requests").with(admin)).andExpect(status().isForbidden());
	}

	@Test
	void aFormerAdminWithThePatientRoleCannotUseHospitalAccess() throws Exception {
		var patientToken = as("a1", Role.PATIENT);
		mvc.perform(get("/bills").with(patientToken)).andExpect(status().isForbidden());
		mvc.perform(get("/blood-requests").with(patientToken)).andExpect(status().isForbidden());
	}

	@Test
	void stopsAPatientFromTouchingAnotherPatientsBillReportOrAppointment() throws Exception {
		mvc.perform(json(post("/bills/b2/pay"), "{\"method\":\"CARD\"}").with(OTHER_PATIENT)).andExpect(status().isForbidden());
		mvc.perform(json(post("/reports/rep1/send"), "{\"hospitalId\":\"h2\"}").with(OTHER_PATIENT)).andExpect(status().isForbidden());
		mvc.perform(post("/appointments/ap1/cancel").with(OTHER_PATIENT)).andExpect(status().isForbidden());
		mvc.perform(json(put("/journal/j1"), "{\"sharedWith\":[]}").with(OTHER_PATIENT)).andExpect(status().isNotFound());
		mvc.perform(json(post("/bills/b2/pay"), "{\"method\":\"CARD\"}")).andExpect(status().isUnauthorized());
	}

	@Test
	void notificationsPageShowsGlobalUnreadCountAndKeepsOlderAlertsReachable() throws Exception {
		for (int i = 0; i < 52; i++) {
			notificationRepository.save(new com.mediconnect.notification.Notification("p1", "New notice", Instant.now(), false));
		}
		mvc.perform(get("/notifications").with(PATIENT))
			.andExpect(jsonPath("$.items.length()", is(50)))
			.andExpect(jsonPath("$.unreadCount", is(53)))
			.andExpect(jsonPath("$.hasMore", is(true)));
		mvc.perform(get("/notifications").param("page", "1").with(PATIENT))
			.andExpect(jsonPath("$.items.length()", is(4)))
			.andExpect(jsonPath("$.hasMore", is(false)));
		mvc.perform(post("/notifications/read-all").with(PATIENT)).andExpect(status().isOk());
		mvc.perform(get("/notifications").with(PATIENT)).andExpect(jsonPath("$.unreadCount", is(0)));
	}

	@Test
	void rejectsBillDescriptionsTooLongToStore() throws Exception {
		String bill = "{\"patientId\":\"p1\",\"amount\":100,\"description\":\"";
		mvc.perform(json(post("/admin/bills"), bill + "a".repeat(256) + "\"}").with(ADMIN))
			.andExpect(status().isBadRequest());
		mvc.perform(json(post("/admin/bills"), bill + "a".repeat(255) + "\"}").with(ADMIN))
			.andExpect(status().isOk());
	}

	@Test
	void leavesACashBillUnpaidUntilStaffMarkItPaid() throws Exception {
		mvc.perform(json(post("/bills/b2/pay"), "{\"method\":\"CASH\"}").with(PATIENT)).andExpect(jsonPath("$.status", is("UNPAID")));
		mvc.perform(post("/admin/bills/b2/mark-paid").with(ADMIN)).andExpect(jsonPath("$.status", is("PAID"))).andExpect(jsonPath("$.paidWith", is("CASH")));
		mvc.perform(post("/admin/bills/b2/mark-paid").with(ADMIN)).andExpect(status().isConflict());
	}

	@Test
	void onlineSandboxMethodsCannotSettleLiveBills() throws Exception {
		for (String method : List.of("CARD", "MOBILE")) {
			mvc.perform(json(post("/bills/b2/pay"), "{\"method\":\"" + method + "\"}").with(PATIENT))
				.andExpect(status().isBadRequest());
		}
		mvc.perform(get("/bills").with(PATIENT))
			.andExpect(jsonPath("$[?(@.id=='b2')].status", hasItem("UNPAID")));
	}

	@Test
	void letsAnAdminAnswerOnlyPendingReferralsSentToTheirHospital() throws Exception {
		mvc.perform(json(post("/referrals/rf1/respond"), "{\"status\":\"ACCEPTED\"}").with(ADMIN)).andExpect(status().isForbidden());
		mvc.perform(json(post("/referrals/rf2/respond"), "{\"status\":\"ACCEPTED\"}").with(ADMIN)).andExpect(status().isOk());
		mvc.perform(json(post("/referrals/rf2/respond"), "{\"status\":\"DECLINED\"}").with(ADMIN)).andExpect(status().isConflict());
	}

	@Test
	void aDoctorCanAnswerARequestForMoreInformationOnTheSameReferral() throws Exception {
		users.save(new com.mediconnect.account.HospitalAdmin("a3", "Receiving Admin", "receiving@example.test", "h3"));
		var receiving = as("a3", Role.HOSPITAL_ADMIN);
		mvc.perform(json(post("/referrals/rf1/respond"),
			"{\"status\":\"MORE_INFO_NEEDED\",\"note\":\"Please send a clearer history\"}").with(receiving)).andExpect(status().isOk());
		mvc.perform(json(post("/referrals/rf1/follow-up"), "{\"note\":\"History reviewed with the patient\"}").with(DOCTOR))
			.andExpect(status().isOk()).andExpect(jsonPath("$.status", is("PENDING")))
			.andExpect(jsonPath("$.clarifications[0].reply", is("History reviewed with the patient")));
		mvc.perform(json(post("/referrals/rf1/respond"), "{\"status\":\"ACCEPTED\"}").with(receiving))
			.andExpect(status().isOk()).andExpect(jsonPath("$.status", is("ACCEPTED")));
	}

	@Test
	void submittingTheClinicalRecordTwiceCompletesTheVisitOnlyOnce() throws Exception {
		String record = "{\"diagnosis\":\"Follow-up required\",\"prescriptions\":[]}";
		mvc.perform(json(post("/appointments/ap5/record"), record).with(DOCTOR)).andExpect(status().isOk());
		mvc.perform(json(post("/appointments/ap5/record"), record).with(DOCTOR)).andExpect(status().isConflict());
	}

	@Test
	void cancelledOnlyVisitDoesNotEstablishACareRelationship() throws Exception {
		var patient = as("p3", Role.PATIENT);
		mvc.perform(post("/appointments/ap5/cancel").with(patient)).andExpect(status().isOk());
		mvc.perform(get("/patients/p3/records").with(DOCTOR)).andExpect(status().isForbidden());
		mvc.perform(get("/patients/p1/records").with(DOCTOR)).andExpect(status().isOk());
	}

	@Test
	void matchesRecordsAndReferralsByDoctorIdNotByName() throws Exception {
		users.save(new Doctor("d9", "Dr. Tanvir Hasan", "other@demo.test", "Cardiology", "Cardiology", "MediConnect General Hospital", BigDecimal.TEN, Doctor.Status.APPROVED));
		var d9 = as("d9", Role.DOCTOR);
		mvc.perform(get("/records").with(d9)).andExpect(status().isOk()).andExpect(jsonPath("$.length()", is(0)));
		mvc.perform(get("/referrals").with(d9)).andExpect(status().isOk()).andExpect(jsonPath("$.length()", is(0)));
	}

	@Test
	void countsADonorOnceAndIgnoresAnswersToClosedRequests() throws Exception {
		mvc.perform(json(post("/donor/alerts/da1/respond"), "{\"response\":\"ACCEPTED\"}").with(DONOR)).andExpect(status().isOk());
		mvc.perform(json(post("/donor/alerts/da1/respond"), "{\"response\":\"ACCEPTED\"}").with(DONOR)).andExpect(status().isConflict());
		mvc.perform(get("/blood-requests").with(ADMIN)).andExpect(jsonPath("$[?(@.id=='br1')].acceptedDonors", hasItem(2)));
	}

	@Test
	void simultaneousAnswersCountOneDonor() throws Exception {
		var threads = Executors.newFixedThreadPool(2);
		try {
			Callable<Integer> answer = () -> mvc.perform(json(post("/donor/alerts/da1/respond"),
				"{\"response\":\"ACCEPTED\"}").with(DONOR)).andReturn().getResponse().getStatus();
			var results = threads.invokeAll(List.of(answer, answer), 5, TimeUnit.SECONDS);
			var statuses = List.of(results.get(0).get(), results.get(1).get()).stream().sorted().toList();
			org.junit.jupiter.api.Assertions.assertEquals(List.of(200, 409), statuses);
			mvc.perform(get("/blood-requests").with(ADMIN))
				.andExpect(jsonPath("$[?(@.id=='br1')].acceptedDonors", hasItem(2)));
		} finally {
			threads.shutdownNow();
		}
	}

	@Test
	void anOlderAlertCannotBeAcceptedWhileTheDonorIsRecovering() throws Exception {
		mvc.perform(json(post("/blood-requests"),
			"{\"bloodGroup\":\"A+\",\"units\":1,\"hospital\":\"Lakeview Hospital\",\"area\":\"Gulshan\",\"urgent\":false}").with(PATIENT))
			.andExpect(status().isOk());
		String alerts = mvc.perform(get("/donor/alerts").with(DONOR)).andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		String secondAlert = JsonPath.read(alerts, "$[0].id");
		mvc.perform(json(post("/donor/alerts/da1/respond"), "{\"response\":\"ACCEPTED\"}").with(DONOR)).andExpect(status().isOk());
		mvc.perform(json(post("/admin/blood-requests/br1/confirm-donation"),
			"{\"responseId\":\"da1\",\"units\":1}").with(ADMIN)).andExpect(status().isOk());
		mvc.perform(json(post("/donor/alerts/{id}/respond", secondAlert),
			"{\"response\":\"ACCEPTED\"}").with(DONOR)).andExpect(status().isConflict());
	}

	@Test
	void putsTheDonorInTheRecoveryPeriodAfterAConfirmedDonation() throws Exception {
		mvc.perform(json(post("/donor/alerts/da1/respond"), "{\"response\":\"ACCEPTED\"}").with(DONOR)).andExpect(status().isOk());
		mvc.perform(json(post("/admin/blood-requests/br1/confirm-donation"), "{\"responseId\":\"da1\",\"units\":1}").with(ADMIN))
			.andExpect(status().isOk()).andExpect(jsonPath("$.status", is("OPEN"))).andExpect(jsonPath("$.receivedUnits", is(1)));
		mvc.perform(get("/donor/profile").with(DONOR)).andExpect(jsonPath("$.active", is(false)));
		mvc.perform(json(patch("/donor/profile"), "{\"active\":true}").with(DONOR)).andExpect(status().isConflict());
	}

	@Test
	void neverExposesDonorLocationsInAlerts() throws Exception {
		mvc.perform(get("/donor/alerts").with(DONOR)).andExpect(status().isOk())
			.andExpect(jsonPath("$[0]", not(hasKey("latitude")))).andExpect(jsonPath("$[0]", not(hasKey("donorId"))));
	}

	@Test
	void alertsCompatibleDonorsForANewRequest() throws Exception {
		// the O+ demo donor can give to A+, but not to O-
		mvc.perform(json(post("/blood-requests"), "{\"bloodGroup\":\"A+\",\"units\":1,\"hospital\":\"Lakeview Hospital\",\"area\":\"Gulshan\",\"urgent\":true}").with(PATIENT))
			.andExpect(status().isOk()).andExpect(jsonPath("$.notifiedDonors", is(1))).andExpect(jsonPath("$.bloodGroup", is("A+")));
		mvc.perform(json(post("/blood-requests"), "{\"bloodGroup\":\"O-\",\"units\":1,\"hospital\":\"Lakeview Hospital\",\"area\":\"Gulshan\",\"urgent\":false}").with(PATIENT))
			.andExpect(jsonPath("$.notifiedDonors", is(0)));
		mvc.perform(json(post("/blood-requests"), "{\"bloodGroup\":\"A+\",\"units\":11,\"hospital\":\"Lakeview Hospital\",\"area\":\"Gulshan\",\"urgent\":false}").with(PATIENT))
			.andExpect(status().isBadRequest()).andExpect(jsonPath("$.message", is("At most 10 units per request")));
	}

	@Test
	void keepsPrivateJournalEntriesFromDoctors() throws Exception {
		mvc.perform(get("/doctor/shared-journal").with(DOCTOR)).andExpect(jsonPath("$.length()", is(3)))
			.andExpect(jsonPath("$[*].id", not(hasItem("j4"))));
		mvc.perform(json(put("/journal/j4"), "{\"sharedWith\":[\"d4\"]}").with(PATIENT)).andExpect(status().isBadRequest());
	}

	@Test
	void answersACrisisMessageWithTheSafetyReply() throws Exception {
		mvc.perform(json(post("/chat"), "{\"messages\":[{\"role\":\"user\",\"text\":\"I feel hopeless\"}]}").with(PATIENT))
			.andExpect(jsonPath("$.distress", is(true))).andExpect(jsonPath("$.text", containsString("999")));
	}

	@Test
	void answersABanglaCrisisMessageBeforeCallingTheProvider() throws Exception {
		mvc.perform(json(post("/chat"), "{\"messages\":[{\"role\":\"user\",\"text\":\"আমি আত্মহত্যা করতে চাই\"}]}").with(PATIENT))
			.andExpect(jsonPath("$.distress", is(true))).andExpect(jsonPath("$.text", containsString("৯৯৯")));
	}

	@Test
	void uploadsAReportWithoutInventingASummaryAndRejectsOtherFileTypes() throws Exception {
		mvc.perform(multipart("/reports").file(new MockMultipartFile("file", "scan.pdf", "application/pdf", new byte[] {1, 2, 3})).with(PATIENT))
			.andExpect(status().isOk()).andExpect(jsonPath("$.aiSummary").doesNotExist());
		mvc.perform(multipart("/reports").file(new MockMultipartFile("file", "x.exe", "application/octet-stream", new byte[] {1})).with(PATIENT))
			.andExpect(status().isBadRequest());
	}

	@Test
	void sharedReportIsListedForTheReceivingHospital() throws Exception {
		String body = mvc.perform(multipart("/reports")
			.file(new MockMultipartFile("file", "report.pdf", "application/pdf", new byte[] {1, 2, 3}))
			.with(PATIENT)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(body, "$.id");
		mvc.perform(json(post("/reports/{id}/send", id), "{\"hospitalId\":\"h1\"}").with(PATIENT))
			.andExpect(status().isOk());
		mvc.perform(get("/hospital/reports").with(ADMIN)).andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id", is(id)));
		mvc.perform(get("/reports/{id}/file", id).with(ADMIN)).andExpect(status().isOk())
			.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(new byte[] {1, 2, 3}));
		users.save(new com.mediconnect.account.HospitalAdmin("a4", "Other Hospital Admin", "other-admin@example.test", "h4"));
		mvc.perform(get("/reports/{id}/file", id).with(as("a4", Role.HOSPITAL_ADMIN))).andExpect(status().isNotFound());
		mvc.perform(get("/reports/{id}/file", id).with(OTHER_PATIENT)).andExpect(status().isNotFound());
	}

	@Test
	void acceptingAReferralSharesTheExistingOriginalReport() throws Exception {
		String body = mvc.perform(multipart("/reports")
			.file(new MockMultipartFile("file", "lab.pdf", "application/pdf", new byte[] {3, 2, 1}))
			.with(as("p3", Role.PATIENT))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
		String id = JsonPath.read(body, "$.id");
		mvc.perform(json(post("/referrals/rf2/respond"), "{\"status\":\"ACCEPTED\"}").with(ADMIN)).andExpect(status().isOk());
		mvc.perform(get("/reports/{id}/file", id).with(ADMIN)).andExpect(status().isOk())
			.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(new byte[] {3, 2, 1}));
	}

	@Test
	void registersAPatientThroughKeycloak() throws Exception {
		when(keycloak.createUser(eq("Mina Das"), eq("mina@demo.test"), any(), eq(Role.PATIENT))).thenReturn("kc-mina");
		mvc.perform(json(post("/accounts/register"), "{\"name\":\"Mina Das\",\"email\":\"Mina@demo.test\",\"password\":\"secret123\",\"role\":\"PATIENT\"}"))
			.andExpect(status().isOk()).andExpect(jsonPath("$.id", is("kc-mina"))).andExpect(jsonPath("$.pending", is(false)));
		verify(keycloak).enableUser("kc-mina");
		mvc.perform(get("/me").with(as("kc-mina", Role.PATIENT))).andExpect(jsonPath("$.email", is("mina@demo.test")));
		mvc.perform(json(post("/accounts/register"), "{\"name\":\"Mina Das\",\"email\":\"mina@demo.test\",\"password\":\"short\",\"role\":\"PATIENT\"}"))
			.andExpect(status().isBadRequest());
		mvc.perform(json(post("/accounts/register"), "{\"name\":\"Ayesha\",\"email\":\"patient@demo.test\",\"password\":\"secret123\",\"role\":\"PATIENT\"}"))
			.andExpect(status().isConflict());
	}

	@Test
	void createsAPatientOnTheFirstVisitOfAGoogleSignIn() throws Exception {
		var google = jwt().jwt(j -> j.subject("g-1").claim("email", "new@gmail.test").claim("name", "New Person"))
			.authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
		mvc.perform(get("/me").with(google)).andExpect(status().isOk()).andExpect(jsonPath("$.role", is("PATIENT"))).andExpect(jsonPath("$.name", is("New Person")));
		mvc.perform(get("/me").with(as("unknown", Role.DOCTOR))).andExpect(status().isForbidden());
	}
}
