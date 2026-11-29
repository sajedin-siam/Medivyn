package com.mediconnect.blood;

import com.mediconnect.account.Donor;
import java.util.List;

/** Who gets alerted for a request. A different rule (e.g. by distance) is a different bean. */
public interface MatchingStrategy {

	List<Donor> match(BloodRequest request);
}
