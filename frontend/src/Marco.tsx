import { Bell, CalendarDays, ChevronLeft, FolderKanban, House, LogOut, Menu, MessageCircle, Plus, Settings, ShieldCheck, Ticket, UserRound, UsersRound, type LucideIcon } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router';
import { useChats, useClubesDe, useProximos, usePublicaciones, useSinLeer } from './api/consultas';
import { useMiPerfil, useSesion, useYo } from './api/sesion';
import { useTiempoReal } from './api/tiempoReal';
import { diaCorto, fecha, hora, mesCorto } from './texto';
import { Avatar, Cargando, Confirmar, Dialogo, Fallo } from './ui/basicos';
import { Marca } from './ui/Logo';

// Los mensajes de despedida son los de la RedU original.
const DESPEDIDAS = [
  '¿Seguro que quieres cerrar sesión?',
  '¿De verdad quieras irte? ¿De verdad de adevis verdaderamente?',
  '¿Seguro que quieres irte? ¿No quieres hablarlo con un café primero?',
  '¿Seguro que quieres salir? ¡Hay cookies recién horneadas!',
  'Todas las promesas de mi amor serán contigo... ¿Por qué te vas?... ¿Por qué te vas?',
  '¡Ey! Justo estábamos empezando a divertirnos por aquí.',
  "¿Seguro que no prefieres apretar 'Cancelar'? Tiene un diseño más bonito...",
  'Estás a un clic de romper mi corazoncito digital </3.',
];

interface Destino { a: string; nombre: string; icono: LucideIcon; pendientes?: number }

function useDestinos() {
  const yo = useYo();
  const esAdmin = yo.rol === 'ADMINISTRADOR';
  const chats = useChats();
  const avisos = useSinLeer();
  const porRevisar = usePublicaciones(esAdmin ? { tipo: 'PROYECTO', revision: 'PENDIENTE' } : { tipo: 'PROYECTO', revision: 'PENDIENTE', autorId: yo.id });
  const destinos: Destino[] = [
    { a: '/inicio', nombre: 'Inicio', icono: House },
    { a: '/eventos', nombre: 'Eventos', icono: Ticket },
    { a: '/proyectos', nombre: 'Proyectos', icono: FolderKanban },
    { a: '/clubes', nombre: 'Clubes', icono: UsersRound },
    { a: '/personas', nombre: 'Personas', icono: UserRound },
    { a: '/calendario', nombre: 'Calendario', icono: CalendarDays },
    { a: '/chats', nombre: 'Chats', icono: MessageCircle, pendientes: chats.data?.reduce((n, c) => n + c.sinLeer, 0) },
    { a: '/notificaciones', nombre: 'Notificaciones', icono: Bell, pendientes: avisos.data },
  ];
  if (esAdmin) destinos.push({ a: '/administracion', nombre: 'Administración', icono: ShieldCheck, pendientes: porRevisar.data?.pages[0]?.total });
  return destinos;
}

function Entrada({ d }: { d: Destino }) {
  return (
    <NavLink to={d.a} title={d.nombre}>
      <d.icono aria-hidden="true" />
      <span className="nombre">{d.nombre}</span>
      {!!d.pendientes && <span className="pendientes">{d.pendientes > 99 ? '99+' : d.pendientes}<span className="oculto"> sin leer</span></span>}
    </NavLink>
  );
}

function Crear() {
  const [abierto, setAbierto] = useState(false);
  const yo = useYo();
  const clubes = useClubesDe(yo.id);
  const publicaEventos = yo.rol === 'ADMINISTRADOR' || clubes.data?.some((c) => c.puedoGestionar);
  const navegar = useNavigate();
  const ir = (ruta: string) => { setAbierto(false); navegar(ruta); };
  return (
    <>
      <button type="button" className="boton principal crear" title="Publicar" onClick={() => (publicaEventos ? setAbierto(true) : ir('/nuevo/proyecto'))}>
        <Plus aria-hidden="true" /><span className="nombre">{publicaEventos ? 'Publicar' : 'Publicar proyecto'}</span>
      </button>
      <Dialogo titulo="¿Qué quieres publicar?" abierto={abierto} cerrar={() => setAbierto(false)}>
        <div className="opciones">
          <button type="button" onClick={() => ir('/nuevo/evento')}><Ticket aria-hidden="true" /><b>Evento</b><small>Una actividad de tu club, con fecha y lugar.</small></button>
          <button type="button" onClick={() => ir('/nuevo/proyecto')}><FolderKanban aria-hidden="true" /><b>Proyecto</b><small>Una idea para la que buscas equipo.</small></button>
        </div>
      </Dialogo>
    </>
  );
}

function Lateral() {
  const yo = useYo();
  const proximos = useProximos();
  const clubes = useClubesDe(yo.id);
  return (
    <aside className="lateral">
      {!!proximos.data?.length && (
        <section>
          <h2>Próximos eventos</h2>
          {proximos.data.slice(0, 4).map((p) => {
            const cuando = fecha(p.evento!.fecha);
            return (
              <Link key={p.id} to={`/publicacion/${p.id}`} className="proximo">
                <span className="hoja" aria-hidden="true"><b>{cuando.getDate()}</b>{mesCorto(cuando)}</span>
                <span><b>{p.titulo}</b><small>{diaCorto(cuando)}, {hora(cuando)}</small></span>
              </Link>
            );
          })}
        </section>
      )}
      <section>
        <h2>Mis clubes</h2>
        {clubes.data?.length ? clubes.data.map((c) => (
          <Link key={c.id} to={`/clubes/${c.id}`} className="mi-club"><Avatar de={c} tamano={32} /><span>{c.nombre}</span></Link>
        )) : <p className="nota">Sigue un club y aparecerá aquí. <Link to="/clubes">Ver clubes</Link></p>}
      </section>
    </aside>
  );
}

function Contenido() {
  useTiempoReal();
  const yo = useYo();
  const { salir } = useSesion();
  const { pathname } = useLocation();
  const destinos = useDestinos();
  const [plegada, setPlegada] = useState(() => localStorage.getItem('redu.barra') === 'plegada');
  const [mas, setMas] = useState(false);
  const [despedida, setDespedida] = useState<string | null>(null);

  useEffect(() => { window.scrollTo(0, 0); setMas(false); }, [pathname]);

  const plegar = () => {
    localStorage.setItem('redu.barra', plegada ? 'abierta' : 'plegada');
    setPlegada(!plegada);
  };
  const despedirse = () => { setMas(false); setDespedida(DESPEDIDAS[Math.floor(Math.random() * DESPEDIDAS.length)]!); };
  const enBarraMovil = ['/inicio', '/calendario', '/chats', '/notificaciones'].map((a) => destinos.find((d) => d.a === a)!);
  const resto = destinos.filter((d) => !enBarraMovil.includes(d));
  const conLateral = /^\/(inicio|eventos|proyectos|publicacion\/\d+)$/.test(pathname);

  return (
    <div className="marco" data-plegada={plegada || undefined} data-lateral={conLateral || undefined}>
      <a className="saltar" href="#contenido">Saltar al contenido</a>
      <nav className="barra" aria-label="Principal">
        <div className="barra-cabeza">
          <Link to="/inicio" aria-label="RedU, inicio"><Marca /></Link>
          <button type="button" className="icono" onClick={plegar} aria-label={plegada ? 'Abrir la barra' : 'Plegar la barra'}><ChevronLeft /></button>
        </div>
        {destinos.map((d) => <Entrada key={d.a} d={d} />)}
        <Crear />
        <div className="barra-pie">
          <NavLink to={`/personas/${yo.id}`} title="Mi perfil"><Avatar de={yo} tamano={28} /><span className="nombre">{yo.username}</span></NavLink>
          <NavLink to="/ajustes" title="Configuración"><Settings aria-hidden="true" /><span className="nombre">Configuración</span></NavLink>
          <button type="button" onClick={despedirse} title="Cerrar sesión"><LogOut aria-hidden="true" /><span className="nombre">Cerrar sesión</span></button>
        </div>
      </nav>

      <header className="cabecera-movil">
        <Link to="/inicio" aria-label="RedU, inicio"><Marca /></Link>
        <Crear />
      </header>

      <main id="contenido" tabIndex={-1}><Outlet /></main>
      {conLateral && <Lateral />}

      <nav className="barra-movil" aria-label="Principal">
        {enBarraMovil.map((d) => <Entrada key={d.a} d={d} />)}
        <button type="button" onClick={() => setMas(true)}><Menu aria-hidden="true" /><span className="nombre">Más</span></button>
      </nav>
      <Dialogo titulo="Más" abierto={mas} cerrar={() => setMas(false)}>
        <div className="menu-movil">
          {resto.map((d) => <Entrada key={d.a} d={d} />)}
          <NavLink to={`/personas/${yo.id}`}><Avatar de={yo} tamano={24} /><span className="nombre">Mi perfil</span></NavLink>
          <NavLink to="/ajustes"><Settings aria-hidden="true" /><span className="nombre">Configuración</span></NavLink>
          <button type="button" onClick={despedirse}><LogOut aria-hidden="true" /><span className="nombre">Cerrar sesión</span></button>
        </div>
      </Dialogo>
      <Confirmar titulo={despedida ?? ''} accion="Cerrar sesión" abierto={despedida !== null} cerrar={() => setDespedida(null)} alConfirmar={salir} />
    </div>
  );
}

export function Marco() {
  const perfil = useMiPerfil();
  if (perfil.data) return <Contenido />;
  return perfil.error ? <Fallo error={perfil.error} reintentar={() => perfil.refetch()} /> : <Cargando />;
}
