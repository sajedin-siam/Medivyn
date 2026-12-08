alter table bill add column hospital_id varchar(255);
alter table blood_request add column hospital_id varchar(255);

-- Only infer a bill's hospital when the installation had exactly one admin hospital.
update bill
set hospital_id = (select min(hospital_id) from users where role = 'HOSPITAL_ADMIN')
where (select count(distinct hospital_id) from users where role = 'HOSPITAL_ADMIN') = 1
  and not exists (select 1 from users where role = 'HOSPITAL_ADMIN' and hospital_id is null);

-- Ambiguous names stay unassigned until an operator verifies ownership.
update blood_request r
set hospital_id = (select min(h.id) from hospital h where lower(h.name) = lower(r.hospital))
where (select count(*) from hospital h where lower(h.name) = lower(r.hospital)) = 1;

create index bill_hospital_idx on bill (hospital_id);
create index blood_request_hospital_idx on blood_request (hospital_id, status);
