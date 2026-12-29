import { Navigate, Route, Routes, useLocation, useParams } from 'react-router';
import type { ReactElement } from 'react';
import { useSesion } from './api/sesion';
import { Marco } from './Marco';
import { Administracion } from './paginas/Administracion';
import { Ajustes } from './paginas/Ajustes';
import { Calendario } from './paginas/Calendario';
import { Chats } from './paginas/Chats';
import { Clubes } from './paginas/Clubes';
import { ClubPagina } from './paginas/Club';
import { Entrar, Registro } from './paginas/Cuenta';
import { EditarPublicacion, NuevoEvento, NuevoProyecto } from './paginas/Formularios';
import { Inicio } from './paginas/Inicio';
import { Notificaciones } from './paginas/Notificaciones';
import { PersonaPagina } from './paginas/Persona';
import { Personas } from './paginas/Personas';
import { Portada } from './paginas/Portada';
import { PublicacionPagina } from './paginas/Publicacion';
import { Vacio } from './ui/basicos';

const NoExiste = () => <Vacio titulo="Esta página no existe" />;

/** Toma el id de la ruta y reinicia la pantalla cuando cambia, para no arrastrar estado de otra. */
function ConId({ pagina: Pagina }: { pagina: (props: { id: number }) => ReactElement }) {
  const id = Number(useParams().id);
  return Number.isSafeInteger(id) && id > 0 ? <Pagina key={id} id={id} /> : <NoExiste />;
}

function Privado() {
  const { conectado } = useSesion();
  const { pathname, search } = useLocation();
  return conectado ? <Marco /> : <Navigate to="/entrar" replace state={{ desde: pathname + search }} />;
}

export function App() {
  const { conectado } = useSesion();
  return (
    <Routes>
      <Route path="/" element={conectado ? <Navigate to="/inicio" replace /> : <Portada />} />
      <Route path="/entrar" element={<Entrar />} />
      <Route path="/registro" element={<Registro />} />
      <Route element={<Privado />}>
        <Route path="/inicio" element={<Inicio key="inicio" />} />
        <Route path="/eventos" element={<Inicio key="eventos" tipo="EVENTO" />} />
        <Route path="/proyectos" element={<Inicio key="proyectos" tipo="PROYECTO" />} />
        <Route path="/publicacion/:id" element={<ConId pagina={PublicacionPagina} />} />
        <Route path="/publicacion/:id/editar" element={<ConId pagina={EditarPublicacion} />} />
        <Route path="/nuevo/evento" element={<NuevoEvento />} />
        <Route path="/nuevo/proyecto" element={<NuevoProyecto />} />
        <Route path="/clubes" element={<Clubes />} />
        <Route path="/clubes/:id" element={<ConId pagina={ClubPagina} />} />
        <Route path="/personas" element={<Personas />} />
        <Route path="/personas/:id" element={<ConId pagina={PersonaPagina} />} />
        <Route path="/calendario" element={<Calendario />} />
        <Route path="/chats" element={<Chats />} />
        <Route path="/chats/:id" element={<Chats />} />
        <Route path="/notificaciones" element={<Notificaciones />} />
        <Route path="/ajustes" element={<Ajustes />} />
        <Route path="/administracion" element={<Administracion />} />
        <Route path="*" element={<NoExiste />} />
      </Route>
    </Routes>
  );
}
