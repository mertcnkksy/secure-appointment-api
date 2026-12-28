create table users (
    id uuid primary key,
    username varchar(30) not null unique,
    password_hash varchar(255) not null
);

grant select, insert on users to appointments_app;