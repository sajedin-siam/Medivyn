package com.mediconnect.wellbeing;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface JournalRepository extends JpaRepository<JournalEntry, String> {

	List<JournalEntry> findByPatientIdOrderByDateDesc(String patientId);

	Optional<JournalEntry> findByIdAndPatientId(String id, String patientId);

	@Query("select e from JournalEntry e join e.sharedWith s where s = :doctorId order by e.date")
	List<JournalEntry> findSharedWith(String doctorId);
}
