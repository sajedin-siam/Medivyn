-- Historical name-only delivery markers do not authorize access to patient files.
create table medical_report_hospital (
    report_id varchar(64) not null references medical_report(id) on delete cascade,
    hospital_id varchar(255) not null,
    primary key (report_id, hospital_id)
);
create index medical_report_hospital_recipient_idx on medical_report_hospital (hospital_id);
