-- Los proyectos que ya existían estaban publicados, así que quedan aprobados.
alter table proyectos
    add column revision       varchar(20) not null default 'APROBADO' check (revision in ('PENDIENTE', 'APROBADO', 'RECHAZADO')),
    add column motivo_rechazo varchar(200),
    add column aprobado_en    timestamptz;
update proyectos p set aprobado_en = (select publicada_en from publicaciones where id = p.id);
alter table proyectos alter column revision drop default;
create index proyectos_por_revisar on proyectos (id) where revision = 'PENDIENTE';
