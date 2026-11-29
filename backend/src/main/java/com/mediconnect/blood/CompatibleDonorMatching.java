package com.mediconnect.blood;

import com.mediconnect.account.Donor;
import com.mediconnect.account.DonorRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Active donors outside their recovery period whose blood the patient can receive, exact group first.
 * shortcut: no distance filter, since requests carry a hospital name, not coordinates; add PostGIS matching when they do.
 */
@Component
class CompatibleDonorMatching implements MatchingStrategy {

	private final DonorRepository donors;

	CompatibleDonorMatching(DonorRepository donors) {
		this.donors = donors;
	}

	@Override
	public List<Donor> match(BloodRequest request) {
		Instant now = Instant.now();
		return donors.findByActiveTrue().stream()
			.filter(d -> d.canDonate(now) && d.getBloodGroup().canDonateTo(request.getBloodGroup()))
			.sorted(Comparator.comparing(d -> d.getBloodGroup() != request.getBloodGroup()))
			.toList();
	}
}
