import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState, type FormEvent } from 'react';
import { Link } from 'react-router';
import { api, ErrorApi, mensajeDe } from '../api/cliente';
import { usePublicaciones } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Club, Perfil } from '../api/tipos';
import { CARRERAS, DEPARTAMENTOS, nombreDe } from '../texto';
import { Afiche } from '../ui/Afiche';
import { Boton, Campo, Encabezado, useAviso, useTitulo, Vacio } from '../ui/basicos';
import { ListaInfinita, Pestanas } from '../ui/listas';
import { PanelRevision } from '../ui/Revision';
import { Autoria, Detalles, Etiquetas } from '../ui/Tarjeta';

type Seccion = 'revision' | 'club' | 'cuenta';

function Revision() {
  const lista = usePublicaciones({ tipo: 'PROYECTO', revision: 'PENDIENTE' });
  return (
    <ListaInfinita lista={lista} className="feed" vacio={<Vacio titulo="No hay proyectos por revisar" />}>
      {(p) => (
        <article key={p.id} className="tarjeta">
          <Autoria p={p} />
          <Afiche publicacion={p} />
          <Link to={`/publicacion/${p.id}`} className="tarjeta-cuerpo"><h2>{p.titulo}</h2></Link>
          <p className="descripcion">{p.descripcion}</p>
          <Detalles p={p} />
          <Etiquetas de={p.etiquetas} />
          <PanelRevision p={p} />
        </article>
      )}
    </ListaInfinita>
  );
}

function useCreacion<T>(ruta: string, claves: string[], alCrear: (creado: T) => void) {
  const cache = useQueryClient();
  const avisar = useAviso();
  const crear = useMutation({
    mutationFn: (datos: unknown) => api.post<T>(ruta, datos),
    onSuccess: (creado) => { claves.forEach((c) => cache.invalidateQueries({ queryKey: [c] })); alCrear(creado); },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  return { crear, campos: crear.error instanceof ErrorApi ? crear.error.campos : {}, avisar };
}

function NuevoClub() {
  const vacio = { nombre: '', email: '', descripcion: '' };
  const [d, setD] = useState(vacio);
  const { crear, campos, avisar } = useCreacion<Club>('/admin/clubes', ['clubes'], (c) => { setD(vacio); avisar(`${c.nombre} ya está en RedU`); });
  const poner = (campo: keyof typeof d) => (e: { target: { value: string } }) => setD({ ...d, [campo]: e.target.value });
  return (
    <form className="formulario" onSubmit={(e: FormEvent) => { e.preventDefault(); crear.mutate(d); }}>
      <Campo etiqueta="Nombre" error={campos.nombre}><input required maxLength={80} value={d.nombre} onChange={poner('nombre')} /></Campo>
      <Campo etiqueta="Correo del club" error={campos.email}><input type="email" required maxLength={160} value={d.email} onChange={poner('email')} /></Campo>
      <Campo etiqueta="Descripción" error={campos.descripcion}><textarea rows={4} maxLength={1000} value={d.descripcion} onChange={poner('descripcion')} /></Campo>
      <p className="nota">Después de crearlo, entra a su página para ponerle logo y directiva.</p>
      <div className="acciones"><Boton type="submit" variante="principal" cargando={crear.isPending}>Crear club</Boton></div>
    </form>
  );
}

function NuevaCuenta() {
  const vacio = { rol: 'ALUMNO', email: '', username: '', contrasena: '', area: '' };
  const [d, setD] = useState(vacio);
  const { crear, campos, avisar } = useCreacion<Perfil>('/admin/usuarios', ['personas'], (p) => { setD({ ...vacio, rol: d.rol }); avisar(`Cuenta de ${p.username} creada`); });
  const poner = (campo: keyof typeof d) => (e: { target: { value: string } }) => setD({ ...d, [campo]: e.target.value });
  const enviar = (e: FormEvent) => {
    e.preventDefault();
    const { area, ...datos } = d;
    crear.mutate({ ...datos, carrera: d.rol === 'ALUMNO' ? area : null, departamento: d.rol === 'PROFESOR' ? area : null });
  };
  return (
    <form className="formulario" onSubmit={enviar}>
      <Campo etiqueta="Rol"><select value={d.rol} onChange={(e) => setD({ ...d, rol: e.target.value, area: '' })}><option value="ALUMNO">Alumno</option><option value="PROFESOR">Profesor</option><option value="ADMINISTRADOR">Administrador</option></select></Campo>
      <Campo etiqueta="Correo" error={campos.email}><input type="email" autoComplete="off" required maxLength={160} value={d.email} onChange={poner('email')} /></Campo>
      <Campo etiqueta="Nombre de usuario" error={campos.username}><input autoComplete="off" required minLength={3} maxLength={40} value={d.username} onChange={poner('username')} /></Campo>
      {d.rol !== 'ADMINISTRADOR' && (
        <Campo etiqueta={d.rol === 'ALUMNO' ? 'Carrera' : 'Departamento'}>
          <select required value={d.area} onChange={poner('area')}><option value="" disabled>Elige una opción</option>{(d.rol === 'ALUMNO' ? CARRERAS : DEPARTAMENTOS).map((c) => <option key={c} value={c}>{nombreDe(c)}</option>)}</select>
        </Campo>
      )}
      <Campo etiqueta="Contraseña" error={campos.contrasena} ayuda="8 caracteres o más, con mayúscula, minúscula, número y símbolo."><input type="password" autoComplete="new-password" required maxLength={72} value={d.contrasena} onChange={poner('contrasena')} /></Campo>
      <div className="acciones"><Boton type="submit" variante="principal" cargando={crear.isPending}>Crear cuenta</Boton></div>
    </form>
  );
}

export function Administracion() {
  useTitulo('Administración');
  const yo = useYo();
  const [ver, setVer] = useState<Seccion>('revision');
  if (yo.rol !== 'ADMINISTRADOR') return <Vacio titulo="Esta página es solo para la administración" />;
  return (
    <>
      <Encabezado titulo="Administración" />
      <Pestanas<Seccion> etiqueta="Secciones" activa={ver} opciones={[['revision', 'Proyectos por revisar'], ['club', 'Crear club'], ['cuenta', 'Crear cuenta']]} cambiar={setVer} />
      {ver === 'revision' ? <Revision /> : ver === 'club' ? <NuevoClub /> : <NuevaCuenta />}
    </>
  );
}
