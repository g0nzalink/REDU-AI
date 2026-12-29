-- Personas y publicaciones ficticias. Las fechas son relativas para que siempre haya eventos próximos.
insert into usuarios (email, username, contrasena_hash, rol, carrera, departamento, descripcion) values
  ('ana.torres@utec.edu.pe', 'Ana Torres', '__HASH__', 'ALUMNO', 'CIENCIA_DE_LA_COMPUTACION', null, 'Programación competitiva y café. Directiva del CPC.'),
  ('bruno.salas@utec.edu.pe', 'Bruno Salas', '__HASH__', 'ALUMNO', 'INGENIERIA_MECATRONICA', null, 'Construyo cosas que se mueven (a veces).'),
  ('carla.rios@utec.edu.pe', 'Carla Ríos', '__HASH__', 'ALUMNO', 'BIOINGENIERIA', null, 'Violín en Fúsica. Me interesan las prótesis de bajo costo.'),
  ('diego.paz@utec.edu.pe', 'Diego Paz', '__HASH__', 'ALUMNO', 'ADMINISTRACION_Y_NEGOCIOS_DIGITALES', null, 'Busco equipo técnico para mi emprendimiento.'),
  ('elena.vega@utec.edu.pe', 'Elena Vega', '__HASH__', 'ALUMNO', 'INGENIERIA_AMBIENTAL', null, null),
  ('mquispe@utec.edu.pe', 'Marco Quispe', '__HASH__', 'PROFESOR', null, 'CIENCIAS', 'Profesor de Ciencia de Datos.');

insert into membresias (usuario_id, club_id, relacion, desde)
select u.id, c.id, m.relacion, current_date - 60
from (values
  ('ana.torres', 'CPC', 'DIRECTIVA'), ('ana.torres', 'CPC', 'SEGUIDOR'), ('ana.torres', 'UTEC ACM', 'SEGUIDOR'), ('ana.torres', 'Fúsica', 'SEGUIDOR'),
  ('bruno.salas', 'GIIT ROBOTICS', 'DIRECTIVA'), ('bruno.salas', 'CPC', 'MIEMBRO'), ('bruno.salas', 'CPC', 'SEGUIDOR'), ('bruno.salas', 'KON TEAM', 'SEGUIDOR'),
  ('carla.rios', 'Fúsica', 'DIRECTIVA'), ('carla.rios', 'WIE UTEC', 'SEGUIDOR'),
  ('diego.paz', 'CPC', 'SEGUIDOR'), ('diego.paz', 'UTEC Gaming', 'SEGUIDOR'),
  ('elena.vega', 'RUA nodo UTEC', 'DIRECTIVA'), ('elena.vega', 'Fúsica', 'SEGUIDOR')
) as m (correo, club, relacion)
join usuarios u on u.email = m.correo || '@utec.edu.pe'
join clubes c on c.nombre = m.club;

create temporary table demo_pub (n int, id bigint) on commit drop;

with datos (n, correo, titulo, descripcion, horas) as (values
  (1, 'elena.vega', 'Limpieza de playa en Barranco', E'Salimos en bus desde el campus. Llevamos guantes y bolsas; tú trae agua, gorra y bloqueador.\n\nAl volver separamos lo recogido para medir qué residuos son los más comunes.', 190),
  (2, 'diego.paz', 'App para compartir taxi al campus', E'Muchos hacemos la misma ruta todas las mañanas y pagamos por separado. Ya validé la idea con 80 encuestas.\n\nBusco a alguien de backend, alguien de móvil y una persona de diseño.', 150),
  (3, 'bruno.salas', 'Taller: tu primer robot seguidor de línea', E'En tres horas armas, sueldas y programas un robot que sigue una pista. No necesitas experiencia.\n\nLos kits se prestan durante el taller. Cupos por orden de llegada.', 96),
  (4, 'carla.rios', 'Prótesis de mano impresa en 3D', E'Queremos bajar el costo de una prótesis funcional por debajo de 300 soles. Tenemos acceso a la impresora del laboratorio y un primer diseño en CAD.\n\nNos falta apoyo en electrónica y control.', 70),
  (5, 'carla.rios', 'Noche acústica en el patio', E'Micrófono abierto, guitarras, violín y un cajón. Si quieres tocar, comenta con tu nombre y tu canción.', 44),
  (6, 'mquispe', 'Grupo de lectura: modelos de lenguaje', E'Un artículo por semana, conversado sin prisa. Empezamos por los transformers y terminamos con evaluación.\n\nAbierto a cualquier carrera con bases de Python.', 26),
  (7, 'ana.torres', 'Simulacro ICPC por equipos', E'Cinco horas, diez problemas y un globo por cada uno que resuelvas. Trae tu equipo de tres o ven sin equipo y te ayudamos a formar uno.\n\nReglas: https://icpc.global', 5),
  (8, 'elena.vega', 'Mapa de áreas verdes del distrito', E'Queremos medir la sombra de cada parque con fotos y sensores baratos, y publicar los datos para que cualquiera los use.', 2)
), nuevas as (
  insert into publicaciones (autor_id, titulo, descripcion, publicada_en)
  select u.id, d.titulo, d.descripcion, now() - make_interval(hours => d.horas)
  from datos d join usuarios u on u.email = d.correo || '@utec.edu.pe' order by d.n
  returning id, titulo
)
insert into demo_pub select d.n, p.id from nuevas p join datos d using (titulo);

insert into eventos (id, club_id, fecha, lugar)
select p.id, c.id, current_date + e.dias + e.hora, e.lugar
from (values
  (1, 'RUA nodo UTEC', 11, time '08:00', 'Playa Los Yuyos, Barranco'),
  (3, 'GIIT ROBOTICS', 6, time '15:00', 'Laboratorio de Mecatrónica'),
  (5, 'Fúsica', 3, time '18:30', 'Patio central'),
  (7, 'CPC', 2, time '09:00', 'Laboratorio A-602')
) as e (n, club, dias, hora, lugar)
join demo_pub p on p.n = e.n join clubes c on c.nombre = e.club;

-- El último queda pendiente para poder probar la revisión administrativa.
insert into proyectos (id, capacidad, estado, cierre, revision, aprobado_en)
select p.id, d.capacidad, 'ACTIVO', current_date + d.dias,
       case when p.n = 8 then 'PENDIENTE' else 'APROBADO' end, case when p.n <> 8 then now() end
from (values (2, 3, 20), (4, 2, 35), (6, 15, null::int), (8, 5, 40)) as d (n, capacidad, dias) join demo_pub p on p.n = d.n;

insert into publicacion_etiquetas (publicacion_id, etiqueta)
select p.id, e.etiqueta
from (values (1, 'VOLUNTARIADO'), (1, 'SOSTENIBILIDAD'), (2, 'EMPRENDIMIENTO'), (2, 'TECNOLOGIA'), (2, 'MOVILIDAD'),
  (3, 'TALLER'), (3, 'TECNOLOGIA'), (4, 'SALUD'), (4, 'INVESTIGACION'), (4, 'INNOVACION'), (5, 'MUSICA'), (5, 'CULTURA'),
  (6, 'IA'), (6, 'INVESTIGACION'), (6, 'GRUPO'), (8, 'SOSTENIBILIDAD'), (8, 'INVESTIGACION'), (7, 'COMPETENCIA'), (7, 'EQUIPO')) as e (n, etiqueta)
join demo_pub p on p.n = e.n;

insert into me_gusta (publicacion_id, usuario_id)
select p.id, u.id from demo_pub p cross join usuarios u where p.n <> 8 and u.rol <> 'ADMINISTRADOR' and (p.id * 7 + u.id * 5) % 9 < 5;

insert into asistencias (publicacion_id, usuario_id)
select e.id, u.id from eventos e cross join usuarios u where u.rol = 'ALUMNO' and (e.id * 3 + u.id * 4) % 7 < 4;

insert into comentarios (publicacion_id, autor_id, contenido, creado_en)
select p.id, u.id, c.contenido, now() - make_interval(mins => c.minutos)
from (values
  (7, 'bruno.salas', '¿Se puede ir con un equipo de dos?', 200), (7, 'ana.torres', 'Sí, y si alguien viene solo los juntamos.', 180),
  (5, 'elena.vega', 'Me apunto con una de Chabuca Granda.', 900), (4, 'bruno.salas', 'Puedo ayudar con la parte de control. Te escribo.', 2400),
  (2, 'ana.torres', '¿Ya tienen definido el stack?', 4000)
) as c (n, correo, contenido, minutos)
join demo_pub p on p.n = c.n join usuarios u on u.email = c.correo || '@utec.edu.pe';

insert into notificaciones (usuario_id, tipo, mensaje, publicacion_id, creada_en)
select u.id, 'COMENTARIO', 'Bruno Salas comentó en «Simulacro ICPC por equipos»', p.id, now() - interval '200 minutes'
from usuarios u, demo_pub p where u.email = 'ana.torres@utec.edu.pe' and p.n = 7
union all
select u.id, 'EVENTO_NUEVO', 'Fúsica publicó un evento: «Noche acústica en el patio»', p.id, now() - interval '44 hours'
from usuarios u, demo_pub p where u.email = 'ana.torres@utec.edu.pe' and p.n = 5;

with c as (
  insert into conversaciones (usuario_a_id, usuario_b_id)
  select least(a.id, b.id), greatest(a.id, b.id) from usuarios a, usuarios b
  where a.email = 'ana.torres@utec.edu.pe' and b.email = 'diego.paz@utec.edu.pe'
  returning id
)
insert into mensajes (conversacion_id, autor_id, contenido, enviado_en)
select c.id, u.id, m.contenido, now() - make_interval(mins => m.minutos)
from c, (values
  ('diego.paz', '¡Hola, Ana! Vi tu comentario en el proyecto.', 95),
  ('diego.paz', 'Pensábamos en Spring Boot y React. ¿Te animas?', 94)
) as m (correo, contenido, minutos)
join usuarios u on u.email = m.correo || '@utec.edu.pe'
order by m.minutos desc;
