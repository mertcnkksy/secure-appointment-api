alter table users
    add column role varchar(20) not null default 'USER'
        constraint users_role_check check (role in ('USER', 'ADMIN'));

revoke insert on users from appointments_app;
grant insert (id, username, password_hash) on users to appointments_app;
