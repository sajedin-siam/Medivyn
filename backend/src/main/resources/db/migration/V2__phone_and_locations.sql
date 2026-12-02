-- Optional phone for SMS alerts, and coordinates for matching blood donors by distance.
alter table users add column phone varchar(20);
alter table users add column latitude float(53);
alter table users add column longitude float(53);
alter table hospital add column latitude float(53);
alter table hospital add column longitude float(53);
