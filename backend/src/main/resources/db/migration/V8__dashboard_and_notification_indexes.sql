create index appointment_date_time_idx on appointment (date_time);
create index referral_hospital_status_idx on referral (hospital_id, status);
create index notification_user_history_idx on notification (user_id, created_at desc, id desc);
create index notification_unread_idx on notification (user_id) where not is_read;
