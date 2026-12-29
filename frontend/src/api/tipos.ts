export type Rol = 'ALUMNO' | 'PROFESOR' | 'ADMINISTRADOR';
export type Relacion = 'SEGUIDOR' | 'MIEMBRO' | 'DIRECTIVA';
export type Tipo = 'EVENTO' | 'PROYECTO';
export type EstadoProyecto = 'ACTIVO' | 'INACTIVO' | 'CERRADO';
export type Revision = 'PENDIENTE' | 'APROBADO' | 'RECHAZADO';

export interface Pagina<T> {
  contenido: T[];
  pagina: number;
  tamano: number;
  total: number;
  hayMas: boolean;
}

export interface Persona {
  id: number;
  username: string;
  fotoUrl: string | null;
}

export interface Perfil extends Persona {
  email: string;
  descripcion: string | null;
  rol: Rol;
  carrera: string | null;
  departamento: string | null;
}

export interface Sesion {
  token: string;
  expiraEn: string;
  usuario: Perfil;
}

export interface ClubResumen {
  id: number;
  nombre: string;
  logoUrl: string | null;
}

export interface Club extends ClubResumen {
  email: string;
  descripcion: string;
  seguidores: number;
  misRelaciones: Relacion[];
  puedoGestionar: boolean;
}

export interface Publicacion {
  id: number;
  tipo: Tipo;
  titulo: string;
  descripcion: string;
  imagenUrl: string | null;
  etiquetas: string[];
  publicadaEn: string;
  modificadaEn: string | null;
  autor: Persona;
  meGusta: number;
  leDiMeGusta: boolean;
  comentarios: number;
  puedoEditar: boolean;
  puedoEliminar: boolean;
  evento: { club: ClubResumen; fecha: string; lugar: string; asistentes: number; asisto: boolean } | null;
  proyecto: {
    capacidad: number;
    estado: EstadoProyecto;
    cierre: string | null;
    revision: Revision;
    motivoRechazo: string | null;
  } | null;
}

export interface Comentario {
  id: number;
  contenido: string;
  creadoEn: string;
  autor: Persona;
  cargo: Relacion | null;
}

export interface Notificacion {
  id: number;
  tipo: string;
  mensaje: string;
  publicacionId: number | null;
  leida: boolean;
  creadaEn: string;
}

export interface Mensaje {
  id: number;
  autorId: number;
  contenido: string;
  enviadoEn: string;
}

export interface Chat {
  id: number;
  con: Persona;
  ultimoMensaje: Mensaje | null;
  sinLeer: number;
  creadaEn: string;
}
