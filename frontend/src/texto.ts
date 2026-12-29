/** Los nombres llegan de la API como constantes (CIENCIA_DE_DATOS). Aquí van los que llevan tilde u otra forma. */
const ESPECIALES: Record<string, string> = Object.fromEntries(
  `Académico|Admisión|Asesoría|Capacitación|Ciudadanía|Colaboración|Diálogo|Educación|Energía|Ética|Exposición|Extensión|Formación|Fotografía|Graduación|IA|Inclusión|Innovación|Inscripción|Inspiración|Investigación|Maestría|Mentoría|Motivación|Música|Orientación|Organización|Pasantía|Planificación|Prácticas|Presentación|Proyección|Publicación|Reflexión|Representación|Tecnología|Tutoría|Vinculación|Sistemas de información|Ciencia de la computación|Administración y negocios digitales|Administración y negocios sostenibles|Business Analytics|Ingeniería industrial|Bioingeniería|Ingeniería de la energía|Ingeniería química|Ingeniería ambiental|Ingeniería civil|Ingeniería electrónica|Ingeniería mecatrónica|Ingeniería mecánica|Humanidades, artes y ciencias sociales`
    .split('|')
    .map((nombre) => [sinTildes(nombre).toUpperCase().replaceAll(',', '').replaceAll(' ', '_'), nombre]),
);
ESPECIALES.PUESTA_ESCENA = 'Puesta en escena';

export function sinTildes(texto: string) {
  return texto.normalize('NFD').replace(/\p{M}/gu, '');
}

export function nombreDe(constante: string) {
  const simple = constante.toLowerCase().replaceAll('_', ' ');
  return ESPECIALES[constante] ?? simple.charAt(0).toUpperCase() + simple.slice(1);
}

export const CARRERAS = `SISTEMAS_DE_INFORMACION CIENCIA_DE_DATOS CIENCIA_DE_LA_COMPUTACION CIBERSEGURIDAD ADMINISTRACION_Y_NEGOCIOS_DIGITALES ADMINISTRACION_Y_NEGOCIOS_SOSTENIBLES BUSINESS_ANALYTICS INGENIERIA_INDUSTRIAL BIOINGENIERIA INGENIERIA_DE_LA_ENERGIA INGENIERIA_QUIMICA INGENIERIA_AMBIENTAL INGENIERIA_CIVIL INGENIERIA_ELECTRONICA INGENIERIA_MECATRONICA INGENIERIA_MECANICA`.split(' ');
export const DEPARTAMENTOS = ['CIENCIAS', 'HUMANIDADES_ARTES_Y_CIENCIAS_SOCIALES'];
export const ETIQUETAS = `ACADEMICO ADMISION ALUMNOS ALUMNI ANIVERSARIO ARTE ASESORIA AUTOESTUDIO BIENVENIDA BIENESTAR BOLSA_LABORAL CAPACITACION CHARLA CIENCIA CIUDADANIA CLASES CLUB COLABORACION COMUNIDAD COMPETENCIA CONCURSO CONFERENCIA CONGRESO CONVERSATORIO CREATIVIDAD CULTURA CURSO DEBATE DEPORTES DESAYUNO DESARROLLO DIALOGO DIPLOMADO DIVERSIDAD DOCENTE EDUCACION EGRESADOS ELECTIVO EMPLEABILIDAD EMPRENDIMIENTO ENCUENTRO ENERGIA ENTREVISTA EQUIPO ESPECIALIDAD ESTUDIANTES ETICA EXAMEN EXPERIENCIA EXPOSICION EXTENSION FERIA FERIADO FESTIVAL FINANZAS FORMACION FOTOGRAFIA FUTURO GALA GIRA GRADUACION GRUPO HACKATHON HISTORIA IA IDIOMAS IGUALDAD IMPACTO INCLUSION INNOVACION INSCRIPCION INSPIRACION INSTITUCIONAL INTERNACIONAL INVESTIGACION JORNADA JUSTICIA LANZAMIENTO LIDERAZGO LITERATURA MAESTRIA MENTORIA MESA_REDONDA METAS MOTIVACION MOVILIDAD MUESTRA MUSICA NEGOCIOS NETWORKING NUEVO_INGRESO OBJETIVOS OCUPACIONAL OLIMPIADA ONLINE OPORTUNIDADES ORIENTACION ORGANIZACION PANEL PASANTIA PASEO PENSAMIENTO PERFIL PLANIFICACION PODCAST PONENCIA PRACTICAS PREGRADO PREMIO PRESENTACION PROFESIONAL PROYECCION PUBLICACION PUESTA_ESCENA RECONOCIMIENTO REDES REFLEXION REGISTRO RELACIONES REPRESENTACION RETOS REVISTA ROL SALUD SEMINARIO SERVICIO SIMPOSIO SOCIAL SOSTENIBILIDAD TALLER TECNOLOGIA TESIS TUTORIA VACACIONES VIDA_ESTUDIANTIL VINCULACION VISITA VOLUNTARIADO WEBINAR WORKSHOP`.split(' ');

const LOCAL = 'es-PE';
const formato = (opciones: Intl.DateTimeFormatOptions) => new Intl.DateTimeFormat(LOCAL, opciones);
const DIA_CORTO = formato({ weekday: 'short', day: 'numeric', month: 'short' });
const DIA_LARGO = formato({ weekday: 'long', day: 'numeric', month: 'long' });
const HORA = formato({ hour: 'numeric', minute: '2-digit' });
const FECHA = formato({ day: 'numeric', month: 'short', year: 'numeric' });
const MES = formato({ month: 'short' });

/** Las fechas de eventos llegan sin zona ("2027-01-04T15:00:00") y se leen tal cual, como hora local. */
export const fecha = (iso: string) => new Date(iso);
export const diaCorto = (d: Date) => DIA_CORTO.format(d);
export const diaLargo = (d: Date) => DIA_LARGO.format(d);
export const hora = (d: Date) => HORA.format(d);
export const mesCorto = (d: Date) => MES.format(d).replace('.', '');

/** "2027-01-04" se interpretaría como UTC y mostraría el día anterior en Lima. */
export const fechaDeDia = (dia: string) => FECHA.format(new Date(`${dia}T00:00:00`));

export function haceCuanto(iso: string, ahora = Date.now()) {
  const minutos = Math.floor((ahora - new Date(iso).getTime()) / 60_000);
  if (minutos < 1) return 'ahora';
  if (minutos < 60) return `hace ${minutos} min`;
  if (minutos < 24 * 60) return `hace ${Math.floor(minutos / 60)} h`;
  if (minutos < 7 * 24 * 60) return `hace ${Math.floor(minutos / 1440)} d`;
  return FECHA.format(new Date(iso));
}

const dos = (n: number) => String(n).padStart(2, '0');
/** Fecha local como "aaaa-mm-dd". toISOString la pasaría a UTC y podría cambiar el día. */
export const comoDia = (d: Date) => `${d.getFullYear()}-${dos(d.getMonth() + 1)}-${dos(d.getDate())}`;

export function lunesDe(d: Date) {
  return new Date(d.getFullYear(), d.getMonth(), d.getDate() - ((d.getDay() + 6) % 7));
}

export const sumarDias = (d: Date, n: number) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n);

export const cuantos = (n: number, uno: string, varios: string) => `${n} ${n === 1 ? uno : varios}`;

/** Parte un texto en trozos normales y enlaces, sin comerse el punto final de la frase. */
export function partirEnlaces(texto: string): { texto: string; enlace?: string }[] {
  const partes: { texto: string; enlace?: string }[] = [];
  let desde = 0;
  for (const hallazgo of texto.matchAll(/https?:\/\/[^\s<>"]+/g)) {
    const url = hallazgo[0].replace(/[.,;:!?)\]]+$/, '');
    if (hallazgo.index > desde) partes.push({ texto: texto.slice(desde, hallazgo.index) });
    partes.push({ texto: url.replace(/^https?:\/\//, ''), enlace: url });
    desde = hallazgo.index + url.length;
  }
  if (desde < texto.length) partes.push({ texto: texto.slice(desde) });
  return partes;
}

export const REGLAS_CONTRASENA: [string, RegExp][] = [
  ['8 caracteres o más', /^.{8,72}$/],
  ['Una mayúscula y una minúscula', /(?=.*[a-z])(?=.*[A-Z])/],
  ['Un número', /\d/],
  ['Un símbolo', /[^A-Za-z0-9]/],
];

/** Aviso temprano; quien decide es el servidor. */
export function problemaDeCorreo(correo: string, tipo: 'alumno' | 'profesor') {
  const [usuario = '', dominio] = correo.trim().toLowerCase().split('@');
  if (!usuario || !dominio) return 'Escribe tu correo institucional.';
  if (tipo === 'alumno' && !usuario.includes('.')) return 'El correo de alumno lleva un punto: nombre.apellido@utec.edu.pe';
  if (tipo === 'profesor' && usuario.includes('.')) return 'Ese correo parece de alumno. Cambia el tipo de cuenta.';
  return null;
}
