package com.mediconnect.wellbeing;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/** Private to the patient unless they share it with one of their doctors. */
@Entity
public class JournalEntry extends BaseEntity {

	@Column(nullable = false)
	private String patientId;
	@Column(name = "entry_date")
	private Instant date;
	private int mood;
	@Column(length = 4000)
	private String text;

	/** Doctor ids. */
	@ElementCollection(fetch = FetchType.EAGER)
	private Set<String> sharedWith = new HashSet<>();

	protected JournalEntry() {
	}

	public JournalEntry(String patientId, Instant date, int mood, String text, Set<String> sharedWith) {
		this.patientId = patientId;
		this.date = date;
		this.mood = mood;
		this.text = text;
		this.sharedWith = new HashSet<>(sharedWith);
	}

	public void shareWith(Set<String> doctorIds) {
		sharedWith.clear();
		sharedWith.addAll(doctorIds);
	}

	public String getPatientId() {
		return patientId;
	}

	public Instant getDate() {
		return date;
	}

	public int getMood() {
		return mood;
	}

	public String getText() {
		return text;
	}

	public Set<String> getSharedWith() {
		return sharedWith;
	}
}
