package com.mediconnect.blood;

import com.mediconnect.common.ApiException;
import com.mediconnect.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.Instant;

/**
 * One donor's alert for a request and their answer. It copies the request's public details, so the
 * donor's view never needs the requester or other donors.
 */
@Entity
public class DonorResponse extends BaseEntity {

	public enum Answer { PENDING, ACCEPTED, DECLINED }

	@Column(nullable = false)
	private String requestId;
	@Column(nullable = false)
	private String donorId;
	@Convert(converter = BloodGroup.Converter.class)
	private BloodGroup bloodGroup;
	private int units;
	private String hospital;
	private String area;
	private boolean urgent;
	@Enumerated(EnumType.STRING)
	private Answer response;
	private int unitsDonated;
	private Instant createdAt;

	protected DonorResponse() {
	}

	public DonorResponse(String donorId, String requestId, BloodGroup bloodGroup, int units, String hospital, String area, boolean urgent, Answer response, Instant createdAt) {
		this.requestId = requestId;
		this.donorId = donorId;
		this.bloodGroup = bloodGroup;
		this.units = units;
		this.hospital = hospital;
		this.area = area;
		this.urgent = urgent;
		this.response = response;
		this.createdAt = createdAt;
	}

	public static DonorResponse alert(String donorId, BloodRequest r, Instant now) {
		return new DonorResponse(donorId, r.getId(), r.getBloodGroup(), r.getUnits(), r.getHospital(), r.getArea(), r.isUrgent(), Answer.PENDING, now);
	}

	public void answer(Answer a) {
		if (response != Answer.PENDING) throw ApiException.conflict("You have already answered this request");
		if (a == null || a == Answer.PENDING) throw ApiException.badRequest("Answer accept or decline");
		response = a;
	}

	void confirmDonation(int units) {
		if (response != Answer.ACCEPTED || unitsDonated > 0)
			throw ApiException.conflict("This donor has no outstanding acceptance");
		unitsDonated = units;
	}

	boolean hasDonated() {
		return unitsDonated > 0;
	}

	public String getRequestId() {
		return requestId;
	}

	public String getDonorId() {
		return donorId;
	}

	public BloodGroup getBloodGroup() {
		return bloodGroup;
	}

	public int getUnits() {
		return units;
	}

	public String getHospital() {
		return hospital;
	}

	public String getArea() {
		return area;
	}

	public boolean isUrgent() {
		return urgent;
	}

	public Answer getResponse() {
		return response;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
