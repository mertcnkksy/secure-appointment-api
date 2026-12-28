create table appointments (
    id uuid primary key,
    owner_username varchar(100) not null,
    starts_at timestamp(6) with time zone not null,
    reason varchar(500) not null
);