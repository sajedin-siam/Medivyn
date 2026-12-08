package com.mediconnect.wellbeing;

import com.mediconnect.account.CurrentUser;
import com.mediconnect.account.Doctor;
import com.mediconnect.account.Patient;
import com.mediconnect.account.User;
import com.mediconnect.account.UserRepository;
import com.mediconnect.ai.AiService;
import com.mediconnect.ai.ChatMessage;
import com.mediconnect.ai.Redactor;
import com.mediconnect.appointment.AppointmentRepository;
import com.mediconnect.common.ApiException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WellbeingService {

	private static final Logger log = LoggerFactory.getLogger(WellbeingService.class);

	/** Checked here, before any AI provider, so a crisis always gets the same safe answer. */
	static final Pattern DISTRESS = Pattern.compile("suicid|kill myself|end my life|self.?harm|hurt myself|no reason to live|hopeless", Pattern.CASE_INSENSITIVE);

	static final Pattern BANGLA_DISTRESS = Pattern.compile(
		"আত্মহত্যা|নিজেকে মেরে ফেলতে চাই|নিজের জীবন শেষ করতে চাই|বেঁচে থাকতে চাই না|নিজের ক্ষতি করতে চাই");
	static final String BANGLA_CRISIS_REPLY = "আপনি এমন বোধ করছেন জেনে দুঃখিত। এখনই আপনার ডাক্তার বা বিশ্বাস করেন এমন কাউকে জানান। "
		+ "তাৎক্ষণিক বিপদে থাকলে ৯৯৯ নম্বরে কল করুন।";

	static final String CRISIS_REPLY = "I am really sorry you are feeling this way. You deserve support right now. Please contact your doctor or a mental health helpline, "
		+ "or call 999 if you are in immediate danger. Would you like me to help you book an online session with a mental health doctor?";

	public record JournalDto(String id, String patientId, Instant date, int mood, String text, Set<String> sharedWith) {
		static JournalDto of(JournalEntry e) {
			return new JournalDto(e.getId(), e.getPatientId(), e.getDate(), e.getMood(), e.getText(), Set.copyOf(e.getSharedWith()));
		}
	}

	public record SharedEntryDto(String id, String patientId, String patientName, Instant date, int mood, String text) {
	}

	public record NewEntry(@Min(value = 1, message = "Choose your mood") @Max(value = 5, message = "Choose your mood") int mood,
			@NotBlank(message = "Write something first") @Size(max = 4000, message = "Keep the entry under 4000 characters") String text) {
	}

	public record Sharing(@NotNull @Size(max = 50) Set<String> sharedWith) {
	}

	private final JournalRepository journal;
	private final AppointmentRepository appointments;
	private final UserRepository users;
	private final AiService ai;
	private final CurrentUser current;

	WellbeingService(JournalRepository journal, AppointmentRepository appointments, UserRepository users, AiService ai, CurrentUser current) {
		this.journal = journal;
		this.appointments = appointments;
		this.users = users;
		this.ai = ai;
		this.current = current;
	}

	@Transactional(readOnly = true)
	public List<JournalDto> mine() {
		return journal.findByPatientIdOrderByDateDesc(current.as(Patient.class).getId()).stream().map(JournalDto::of).toList();
	}

	@Transactional
	public JournalDto write(NewEntry e) {
		Patient p = current.as(Patient.class);
		return JournalDto.of(journal.save(new JournalEntry(p.getId(), Instant.now(), e.mood(), e.text().trim(), Set.of())));
	}

	@Transactional
	public JournalDto share(String id, Set<String> doctorIds) {
		Patient p = current.as(Patient.class);
		JournalEntry e = journal.findByIdAndPatientId(id, p.getId()).orElseThrow(ApiException::notFound);
		if (!doctorIds.stream().allMatch(d -> appointments.existsByDoctorIdAndPatientId(d, p.getId())))
			throw ApiException.badRequest("You can only share entries with your own doctors");
		e.shareWith(doctorIds);
		return JournalDto.of(e);
	}

	@Transactional
	public void delete(String id) {
		Patient p = current.as(Patient.class);
		journal.findByIdAndPatientId(id, p.getId()).ifPresent(journal::delete);
	}

	@Transactional(readOnly = true)
	public List<SharedEntryDto> sharedWithMe() {
		Doctor doc = current.as(Doctor.class);
		var entries = journal.findSharedWith(doc.getId());
		Map<String, String> names = users.findAllById(entries.stream().map(JournalEntry::getPatientId).collect(Collectors.toSet())).stream()
			.collect(Collectors.toMap(User::getId, User::getName));
		return entries.stream().map(e -> new SharedEntryDto(e.getId(), e.getPatientId(), names.getOrDefault(e.getPatientId(), ""), e.getDate(), e.getMood(), e.getText())).toList();
	}

	public ChatMessage chat(List<ChatMessage> history) {
		Patient p = current.as(Patient.class);
		if (history.isEmpty()) throw ApiException.badRequest("Write a message first");
		String latest = Normalizer.normalize(history.get(history.size() - 1).text(), Normalizer.Form.NFC);
		if (BANGLA_DISTRESS.matcher(latest).find()) return new ChatMessage("assistant", BANGLA_CRISIS_REPLY, true);
		if (DISTRESS.matcher(latest).find()) return new ChatMessage("assistant", CRISIS_REPLY, true);
		try {
			return ai.reply(history.stream().map(m -> new ChatMessage(m.role(), Redactor.redact(m.text(), p.getName()), m.distress())).toList());
		} catch (RuntimeException e) {
			log.warn("AI chat reply failed", e);
			throw new ApiException(HttpStatus.BAD_GATEWAY, "The assistant is unavailable right now. If you need support, please contact your doctor.");
		}
	}

}
