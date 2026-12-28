create role appointments_app login password '${app_password}';

grant select, insert on appointments to appointments_app;