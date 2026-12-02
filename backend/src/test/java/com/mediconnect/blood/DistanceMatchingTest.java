package com.mediconnect.blood;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mediconnect.account.Donor;
import com.mediconnect.account.DonorRepository;
import com.mediconnect.referral.Hospital;
import com.mediconnect.referral.HospitalRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DistanceMatchingTest {

	static Donor donor(String id, BloodGroup g, Double lat, Double lng) {
		var d = new Donor(id, id, id + "@x.test", g);
		if (lat != null) d.setLocation(lat, lng);
		return d;
	}

	@Test
	void keepsNearbyAndUnlocatedDonorsExactGroupThenNearestFirst() {
		var donors = mock(DonorRepository.class);
		var hospitals = mock(HospitalRepository.class);
		var dhanmondi = new Hospital("h1", "General", "Dhanmondi", 0, List.of(), Hospital.Capacity.AVAILABLE, true).at(23.7461, 90.3742);
		when(hospitals.findFirstByNameIgnoreCase("General")).thenReturn(Optional.of(dhanmondi));
		when(donors.findByActiveTrue()).thenReturn(List.of(
			donor("unknownExact", BloodGroup.A_POS, null, null),
			donor("farExact", BloodGroup.A_POS, 24.0, 90.3742),       // about 28 km north
			donor("nearCompatible", BloodGroup.O_NEG, 23.7470, 90.3750),
			donor("midExact", BloodGroup.A_POS, 23.7925, 90.4078),    // Gulshan, about 6 km
			donor("nearExact", BloodGroup.A_POS, 23.7500, 90.3780),
			donor("wrongGroup", BloodGroup.B_POS, 23.7461, 90.3742)));

		var request = new BloodRequest("p", "P", BloodGroup.A_POS, 1, "General", "Dhanmondi", true, Instant.now());
		var ids = new CompatibleDonorMatching(donors, hospitals, 15).match(request).stream().map(Donor::getId).toList();

		assertEquals(List.of("nearExact", "midExact", "unknownExact", "nearCompatible"), ids);
	}

	@Test
	void withoutHospitalCoordinatesNobodyIsFilteredByDistance() {
		var donors = mock(DonorRepository.class);
		var hospitals = mock(HospitalRepository.class);
		when(hospitals.findFirstByNameIgnoreCase("Unknown Clinic")).thenReturn(Optional.empty());
		when(donors.findByActiveTrue()).thenReturn(List.of(donor("far", BloodGroup.O_POS, 25.0, 91.0)));
		var request = new BloodRequest("p", "P", BloodGroup.O_POS, 1, "Unknown Clinic", "Sylhet", false, Instant.now());
		assertEquals(1, new CompatibleDonorMatching(donors, hospitals, 15).match(request).size());
	}

	@Test
	void haversineMatchesAKnownDistance() {
		// Dhanmondi to Uttara is about 14.5 km in a straight line
		assertEquals(14.5, CompatibleDonorMatching.haversineKm(23.7461, 90.3742, 23.8759, 90.3795), 0.3);
	}
}
