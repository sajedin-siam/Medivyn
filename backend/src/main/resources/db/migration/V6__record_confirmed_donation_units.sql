alter table blood_request add column received_units integer not null default 0;
alter table donor_response add column units_donated integer not null default 0;
-- Keep legacy request status. Individual donors and unit counts cannot be reconstructed.
