package com.mediconnect.referral;

import com.mediconnect.common.BaseEntity;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.OrderColumn;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Hospital extends BaseEntity {

	public enum Capacity { AVAILABLE, LIMITED, UNCONFIRMED }

	private String name;
	private String area;
	/** shortcut: a fixed distance from the main hospital; compute it from coordinates once patients share a location */
	private double distanceKm;
	@Enumerated(EnumType.STRING)
	private Capacity capacity;
	private boolean acceptsReferrals;
	private Double latitude;
	private Double longitude;

	@ElementCollection(fetch = FetchType.EAGER)
	@OrderColumn
	private List<String> services = new ArrayList<>();

	protected Hospital() {
	}

	public Hospital(String id, String name, String area, double distanceKm, List<String> services, Capacity capacity, boolean acceptsReferrals) {
		this.id = id;
		this.name = name;
		this.area = area;
		this.distanceKm = distanceKm;
		this.services = new ArrayList<>(services);
		this.capacity = capacity;
		this.acceptsReferrals = acceptsReferrals;
	}

	public void update(List<String> services, Capacity capacity, boolean acceptsReferrals) {
		this.services.clear();
		this.services.addAll(services);
		this.capacity = capacity;
		this.acceptsReferrals = acceptsReferrals;
	}

	public Hospital at(double latitude, double longitude) {
		this.latitude = latitude;
		this.longitude = longitude;
		return this;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public boolean offers(String service) {
		return services.contains(service);
	}

	public String getName() {
		return name;
	}

	public String getArea() {
		return area;
	}

	public double getDistanceKm() {
		return distanceKm;
	}

	public Capacity getCapacity() {
		return capacity;
	}

	public boolean isAcceptsReferrals() {
		return acceptsReferrals;
	}

	public List<String> getServices() {
		return services;
	}
}
