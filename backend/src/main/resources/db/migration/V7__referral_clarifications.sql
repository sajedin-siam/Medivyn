create table referral_clarification (
    referral_id varchar(64) not null references referral(id) on delete cascade,
    position integer not null,
    request_note varchar(1000),
    reply_note varchar(1000) not null,
    primary key (referral_id, position)
);
