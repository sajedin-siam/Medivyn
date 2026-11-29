package com.mediconnect.audit;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditRepository extends JpaRepository<AuditEntry, String> {

	List<AuditEntry> findTop200ByOrderByAtDesc();
}
