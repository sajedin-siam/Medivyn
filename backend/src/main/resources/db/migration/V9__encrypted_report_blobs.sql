create table encrypted_report_blob (
    storage_key varchar(64) primary key,
    ciphertext bytea not null
);
