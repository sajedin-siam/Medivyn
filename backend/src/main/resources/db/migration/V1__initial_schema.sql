-- Starting schema, generated from the JPA entities. Change it only through new V<n>__*.sql files.

create table appointment (
    date_time timestamp(6) with time zone not null,
    type varchar(31) not null check ((type in ('IN_PERSON','ONLINE'))),
    id varchar(64) not null,
    reason varchar(1000),
    doctor_id varchar(255) not null,
    doctor_name varchar(255),
    meeting_link varchar(255),
    patient_id varchar(255) not null,
    patient_name varchar(255),
    specialty varchar(255),
    status varchar(255) check ((status in ('BOOKED','COMPLETED','CANCELLED'))),
    primary key (id)
);

create table audit_entry (
    occurred_at timestamp(6) with time zone not null,
    id varchar(64) not null,
    target varchar(500),
    action varchar(255) not null,
    actor varchar(255) not null,
    primary key (id)
);

create table bill (
    amount numeric(12,2) not null,
    created_at timestamp(6) with time zone,
    id varchar(64) not null,
    description varchar(255),
    paid_with varchar(255) check ((paid_with in ('CASH','CARD','MOBILE'))),
    patient_id varchar(255) not null,
    patient_name varchar(255),
    status varchar(255) check ((status in ('UNPAID','PAID'))),
    primary key (id)
);

create table blood_request (
    accepted_donors integer not null,
    notified_donors integer not null,
    reminders_sent integer not null,
    units integer not null,
    urgent boolean not null,
    created_at timestamp(6) with time zone,
    last_reminder_at timestamp(6) with time zone,
    id varchar(64) not null,
    area varchar(255),
    blood_group varchar(255) check ((blood_group in ('B+','A+','AB+','B-','A-','AB-','O+','O-'))),
    hospital varchar(255),
    requester_id varchar(255) not null,
    requester_name varchar(255),
    status varchar(255) check ((status in ('OPEN','FULFILLED','CANCELLED'))),
    primary key (id)
);

create table department (
    id varchar(64) not null,
    name varchar(255) not null unique,
    primary key (id)
);

create table donor_response (
    units integer not null,
    urgent boolean not null,
    created_at timestamp(6) with time zone,
    id varchar(64) not null,
    area varchar(255),
    blood_group varchar(255) check ((blood_group in ('B+','A+','AB+','B-','A-','AB-','O+','O-'))),
    donor_id varchar(255) not null,
    hospital varchar(255),
    request_id varchar(255) not null,
    response varchar(255) check ((response in ('PENDING','ACCEPTED','DECLINED'))),
    primary key (id)
);

create table hospital (
    accepts_referrals boolean not null,
    distance_km float(53) not null,
    id varchar(64) not null,
    area varchar(255),
    capacity varchar(255) check ((capacity in ('AVAILABLE','LIMITED','UNCONFIRMED'))),
    name varchar(255),
    primary key (id)
);

create table hospital_services (
    services_order integer not null check ((services_order>=0)),
    hospital_id varchar(64) not null,
    services varchar(255),
    primary key (services_order, hospital_id)
);

create table journal_entry (
    mood integer not null,
    entry_date timestamp(6) with time zone,
    id varchar(64) not null,
    "text" varchar(4000),
    patient_id varchar(255) not null,
    primary key (id)
);

create table journal_entry_shared_with (
    journal_entry_id varchar(64) not null,
    shared_with varchar(255),
    unique (journal_entry_id, shared_with)
);

create table medical_record (
    record_date timestamp(6) with time zone,
    id varchar(64) not null,
    diagnosis varchar(1000),
    notes varchar(4000),
    doctor_id varchar(255) not null,
    doctor_name varchar(255),
    patient_id varchar(255) not null,
    patient_name varchar(255),
    primary key (id)
);

create table medical_record_prescriptions (
    prescriptions_order integer not null check ((prescriptions_order>=0)),
    medical_record_id varchar(64) not null,
    dosage varchar(255),
    duration varchar(255),
    medicine varchar(255),
    primary key (prescriptions_order, medical_record_id)
);

create table medical_report (
    uploaded_at timestamp(6) with time zone,
    id varchar(64) not null,
    ai_summary varchar(2000),
    file_name varchar(255),
    file_type varchar(255),
    patient_id varchar(255) not null,
    storage_key varchar(255),
    primary key (id)
);

create table medical_report_sent_to (
    sent_to_order integer not null check ((sent_to_order>=0)),
    medical_report_id varchar(64) not null,
    sent_to varchar(255),
    primary key (sent_to_order, medical_report_id)
);

create table notification (
    is_read boolean,
    created_at timestamp(6) with time zone,
    id varchar(64) not null,
    "text" varchar(1000) not null,
    user_id varchar(255) not null,
    primary key (id)
);

create table referral (
    created_at timestamp(6) with time zone,
    id varchar(64) not null,
    response_note varchar(1000),
    reason varchar(2000),
    from_doctor varchar(255),
    from_doctor_id varchar(255),
    hospital_id varchar(255) not null,
    hospital_name varchar(255),
    patient_id varchar(255) not null,
    patient_name varchar(255),
    service varchar(255),
    status varchar(255) check ((status in ('PENDING','ACCEPTED','DECLINED','MORE_INFO_NEEDED'))),
    primary key (id)
);

create table users (
    active boolean,
    fee numeric(38,2),
    eligible_from timestamp(6) with time zone,
    last_donation timestamp(6) with time zone,
    role varchar(31) not null check ((role in ('DOCTOR','DONOR','HOSPITAL_ADMIN','PATIENT'))),
    id varchar(64) not null,
    blood_group varchar(255) check ((blood_group in ('B+','A+','AB+','B-','A-','AB-','O+','O-'))),
    department varchar(255),
    email varchar(255) not null unique,
    hospital varchar(255),
    hospital_id varchar(255),
    name varchar(255) not null,
    specialty varchar(255),
    status varchar(255) check ((status in ('PENDING','APPROVED'))),
    primary key (id),
    check (role <> 'DONOR' or (active is not null))
);

alter table if exists hospital_services 
   add constraint FKbn16ig8ymdu1dvrvlna5t3hxh 
   foreign key (hospital_id) 
   references hospital;

alter table if exists journal_entry_shared_with 
   add constraint FK153esmp18am4h4fyid91k0wc8 
   foreign key (journal_entry_id) 
   references journal_entry;

alter table if exists medical_record_prescriptions 
   add constraint FK6ujn2gq6ixhcq5qkpvv9gn99g 
   foreign key (medical_record_id) 
   references medical_record;

alter table if exists medical_report_sent_to 
   add constraint FKad56kg8uwirk99nnptdmt9bb8 
   foreign key (medical_report_id) 
   references medical_report;
