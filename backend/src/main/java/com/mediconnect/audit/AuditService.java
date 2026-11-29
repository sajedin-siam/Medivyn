package com.mediconnect.audit;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

	public record AuditDto(String id, String actor, String action, String target, Instant at) {
	}

	private final AuditRepository repo;

	AuditService(AuditRepository repo) {
		this.repo = repo;
	}

	public void record(String actor, String action, String target) {
		repo.save(new AuditEntry(actor, action, target, Instant.now()));
	}

	@Transactional(readOnly = true)
	public List<AuditDto> recent() {
		return repo.findTop200ByOrderByAtDesc().stream()
			.map(a -> new AuditDto(a.getId(), a.getActor(), a.getAction(), a.getTarget(), a.getAt())).toList();
	}
}
