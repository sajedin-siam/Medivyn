package com.mediconnect.blood;

import com.mediconnect.account.Donor;
import com.mediconnect.account.DonorRepository;
import com.mediconnect.referral.Hospital;
import com.mediconnect.referral.HospitalRepository;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Active donors outside their recovery period whose blood the patient can receive, exact group first, then nearest first.
 * When the request's hospital has coordinates, donors farther than app.blood.max-distance-km are left out. Donors who never
 * shared a location are still alerted, after the located ones: an unknown location is no reason to miss a match.
 */
@Component
class CompatibleDonorMatching implements MatchingStrategy {

	private final DonorRepository donors;
	private final HospitalRepository hospitals;
	private final double maxDistanceKm;

	CompatibleDonorMatching(DonorRepository donors, HospitalRepository hospitals, @Value("${app.blood.max-distance-km}") double maxDistanceKm) {
		this.donors = donors;
		this.hospitals = hospitals;
		this.maxDistanceKm = maxDistanceKm;
	}

	@Override
	public List<Donor> match(BloodRequest request) {
		Instant now = Instant.now();
		Optional<Hospital> at = Optional.ofNullable(request.getHospitalId()).flatMap(hospitals::findById).filter(h -> h.getLatitude() != null && h.getLongitude() != null);
		Comparator<Donor> nearest = Comparator.comparingDouble(d -> distanceKm(at, d) < 0 ? Double.MAX_VALUE : distanceKm(at, d));
		return donors.findByActiveTrue().stream()
			.filter(d -> d.canDonate(now) && d.getBloodGroup().canDonateTo(request.getBloodGroup()))
			.filter(d -> distanceKm(at, d) <= maxDistanceKm)
			.sorted(Comparator.comparing((Donor d) -> d.getBloodGroup() != request.getBloodGroup()).thenComparing(nearest))
			.toList();
	}

	/** Kilometres from the hospital, or -1 when either location is unknown (which passes the distance filter). */
	static double distanceKm(Optional<Hospital> hospital, Donor d) {
		if (hospital.isEmpty() || !d.hasLocation()) return -1;
		return haversineKm(hospital.get().getLatitude(), hospital.get().getLongitude(), d.getLatitude(), d.getLongitude());
	}

	static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
		double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
		double a = Math.pow(Math.sin(dLat / 2), 2) + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
		return 6371 * 2 * Math.asin(Math.sqrt(a));
	}
}
