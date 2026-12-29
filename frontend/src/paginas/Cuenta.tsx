import { useMutation, useQuery } from '@tanstack/react-query';
import { Eye, EyeOff } from 'lucide-react';
import { cloneElement, useState, type FormEvent, type ReactElement, type ReactNode } from 'react';
import { Link, Navigate, useLocation } from 'react-router';
import { api, ErrorApi, mensajeDe } from '../api/cliente';
import { useSesion } from '../api/sesion';
import type { Sesion } from '../api/tipos';
import { CARRERAS, DEPARTAMENTOS, nombreDe, problemaDeCorreo, REGLAS_CONTRASENA } from '../texto';
import { Boton, Campo, useTitulo } from '../ui/basicos';
import { Pestanas } from '../ui/listas';
import { Marca, Pajaro } from '../ui/Logo';

function Hoja({ titulo, children, pie }: { titulo: string; children: ReactNode; pie: ReactNode }) {
  useTitulo(titulo);
  const { conectado } = useSesion();
  const desde = (useLocation().state as { desde?: string } | null)?.desde;
  if (conectado) return <Navigate to={desde ?? '/inicio'} replace />;
  return (
    <div className="cuenta">
      <div className="cuenta-arte" aria-hidden="true"><Pajaro interior="#1b171a" trazo="#fff" /></div>
      <main>
        <Link to="/" aria-label="RedU, portada"><Marca /></Link>
        <h1>{titulo}</h1>
        {children}
        <p className="pie">{pie}</p>
      </main>
    </div>
  );
}

function Contrasena(props: Record<string, unknown>) {
  const [visible, setVisible] = useState(false);
  return (
    <div className="contrasena">
      {cloneElement(<input required maxLength={72} /> as ReactElement<Record<string, unknown>>, { ...props, type: visible ? 'text' : 'password' })}
      <button type="button" className="icono" onClick={() => setVisible(!visible)} aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}>{visible ? <EyeOff /> : <Eye />}</button>
    </div>
  );
}

export function Entrar() {
  const { entrar } = useSesion();
  const { state } = useLocation();
  const [email, setEmail] = useState('');
  const [contrasena, setContrasena] = useState('');
  const demo = useQuery({
    queryKey: ['demo'],
    queryFn: () => api.get<{ email: string; contrasena: string; nombre: string; detalle: string }[]>('/auth/demo'),
    staleTime: Infinity,
  });
  const sesion = useMutation({ mutationFn: (datos: { email: string; contrasena: string }) => api.post<Sesion>('/auth/sesion', datos), onSuccess: entrar });
  const enviar = (e: FormEvent) => { e.preventDefault(); sesion.mutate({ email, contrasena }); };
  return (
    <Hoja titulo="Hola de nuevo" pie={<>¿Primera vez aquí? <Link to="/registro" state={state}>Crea tu cuenta</Link></>}>
      <form onSubmit={enviar}>
        <Campo etiqueta="Correo institucional">
          <input type="email" autoComplete="username" required value={email} onChange={(e) => setEmail(e.target.value)} placeholder="nombre.apellido@utec.edu.pe" />
        </Campo>
        <Campo etiqueta="Contraseña"><Contrasena autoComplete="current-password" value={contrasena} onChange={(e: { target: HTMLInputElement }) => setContrasena(e.target.value)} /></Campo>
        {sesion.error && <p className="nota error" role="alert">{mensajeDe(sesion.error)}</p>}
        <Boton type="submit" variante="principal" className="grande" cargando={sesion.isPending}>Entrar</Boton>
      </form>
      {!!demo.data?.length && (
        <section className="demo">
          <h2>Prueba con una cuenta de ejemplo</h2>
          {demo.data.map((c) => (
            <button key={c.email} type="button" disabled={sesion.isPending} onClick={() => sesion.mutate({ email: c.email, contrasena: c.contrasena })}>
              <b>{c.nombre}</b><small>{c.detalle}</small>
            </button>
          ))}
        </section>
      )}
    </Hoja>
  );
}

export function Registro() {
  const { entrar } = useSesion();
  const { state } = useLocation();
  const [tipo, setTipo] = useState<'alumno' | 'profesor'>('alumno');
  const [datos, setDatos] = useState({ email: '', username: '', contrasena: '', area: '' });
  const [correoTocado, setCorreoTocado] = useState(false);
  const poner = (campo: keyof typeof datos) => (e: { target: { value: string } }) => setDatos({ ...datos, [campo]: e.target.value });
  const registro = useMutation({
    mutationFn: () => {
      const { area, ...comunes } = datos;
      return api.post<Sesion>(`/auth/registro/${tipo}`, tipo === 'alumno' ? { ...comunes, carrera: area } : { ...comunes, departamento: area });
    },
    onSuccess: entrar,
  });
  const campos = registro.error instanceof ErrorApi ? registro.error.campos : {};
  const cumplidas = REGLAS_CONTRASENA.filter(([, regla]) => regla.test(datos.contrasena)).length;
  const problemaCorreo = problemaDeCorreo(datos.email, tipo);
  const enviar = (e: FormEvent) => {
    e.preventDefault();
    setCorreoTocado(true);
    if (!problemaCorreo && cumplidas === REGLAS_CONTRASENA.length) registro.mutate();
  };
  return (
    <Hoja titulo="Crea tu cuenta" pie={<>¿Ya tienes cuenta? <Link to="/entrar" state={state}>Entra</Link></>}>
      <form onSubmit={enviar}>
        <Pestanas etiqueta="Tipo de cuenta" activa={tipo} opciones={[['alumno', 'Soy alumno'], ['profesor', 'Soy profesor']]} cambiar={(t) => { setTipo(t); setDatos({ ...datos, area: '' }); }} />
        <Campo etiqueta="Correo institucional" error={campos.email ?? (correoTocado ? problemaCorreo ?? undefined : undefined)}>
          <input type="email" autoComplete="username" required maxLength={160} value={datos.email} onChange={poner('email')} onBlur={() => setCorreoTocado(datos.email !== '')} />
        </Campo>
        <Campo etiqueta="Nombre de usuario" error={campos.username} ayuda="Así te verá el resto. Entre 3 y 40 caracteres.">
          <input autoComplete="nickname" required minLength={3} maxLength={40} value={datos.username} onChange={poner('username')} />
        </Campo>
        <Campo etiqueta={tipo === 'alumno' ? 'Carrera' : 'Departamento'} error={campos.carrera ?? campos.departamento}>
          <select required value={datos.area} onChange={poner('area')}>
            <option value="" disabled>Elige una opción</option>
            {(tipo === 'alumno' ? CARRERAS : DEPARTAMENTOS).map((c) => <option key={c} value={c}>{nombreDe(c)}</option>)}
          </select>
        </Campo>
        <Campo etiqueta="Contraseña" error={campos.contrasena} ayuda={
          <>
            <span className="fortaleza" data-nivel={cumplidas}><i /><i /><i /><i /></span>
            <span className="reglas">{REGLAS_CONTRASENA.map(([nombre, regla]) => <span key={nombre} data-cumple={regla.test(datos.contrasena) || undefined}>{nombre}</span>)}</span>
          </>
        }>
          <Contrasena autoComplete="new-password" value={datos.contrasena} onChange={poner('contrasena')} />
        </Campo>
        {registro.error && !Object.keys(campos).length && <p className="nota error" role="alert">{mensajeDe(registro.error)}</p>}
        <Boton type="submit" variante="principal" className="grande" cargando={registro.isPending} disabled={cumplidas < REGLAS_CONTRASENA.length}>Crear cuenta</Boton>
      </form>
    </Hoja>
  );
}
