import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Mail, Trash2, UserPlus, X } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { api, mensajeDe, soloImagen } from '../api/cliente';
import { useClub, useListado, usePublicaciones } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Club, Perfil, Persona } from '../api/tipos';
import { cuantos } from '../texto';
import { Avatar, Boton, Confirmar, Consulta, Dialogo, Encabezado, useAviso, useDemorado, useTitulo, Vacio } from '../ui/basicos';
import { BotonImagen } from '../ui/imagen';
import { Buscador, FilaPersona, ListaInfinita, Pestanas } from '../ui/listas';
import { Tarjeta } from '../ui/Tarjeta';
import { BotonSeguir } from './Clubes';

type Cargo = 'directiva' | 'miembros';

/** Agrega o quita a alguien de un club. Lo usan esta página y el perfil de cada persona. */
export function useCargo(clubId: number) {
  const cache = useQueryClient();
  const avisar = useAviso();
  return useMutation({
    mutationFn: ({ usuarioId, cargo, quitar }: { usuarioId: number; cargo: Cargo; quitar?: boolean }) => {
      const ruta = `/clubes/${clubId}/${cargo}/${usuarioId}`;
      return quitar ? api.borrar(ruta) : api.put(ruta);
    },
    onSuccess: () => Promise.all(['personas-club', 'clubes-de', 'club', 'clubes'].map((clave) => cache.invalidateQueries({ queryKey: [clave] }))),
    onError: (e) => avisar(mensajeDe(e), true),
  });
}

function Agregar({ club, cargo, abierto, cerrar }: { club: Club; cargo: Cargo; abierto: boolean; cerrar: () => void }) {
  const [texto, setTexto] = useState('');
  const personas = useListado<Perfil>('personas', '/usuarios', { q: useDemorado(texto.trim()) });
  const cambiar = useCargo(club.id);
  const avisar = useAviso();
  return (
    <Dialogo titulo={cargo === 'directiva' ? 'Agregar a la directiva' : 'Agregar miembro'} abierto={abierto} cerrar={cerrar}>
      <Buscador valor={texto} cambiar={setTexto} texto="Buscar por nombre o correo" />
      <ListaInfinita lista={personas} vacio={<p className="nota">No encontramos a nadie.</p>}>
        {(p) => (
          <FilaPersona key={p.id} persona={p} detalle={p.email}>
            <Boton cargando={cambiar.isPending} onClick={() => cambiar.mutate({ usuarioId: p.id, cargo }, { onSuccess: () => { avisar(`Agregaste a ${p.username}`); cerrar(); } })}>Agregar</Boton>
          </FilaPersona>
        )}
      </ListaInfinita>
    </Dialogo>
  );
}

function Grupo({ club, cargo, titulo }: { club: Club; cargo: Cargo | 'seguidores'; titulo: string }) {
  const ruta = `/clubes/${club.id}/${cargo}`;
  const personas = useQuery({ queryKey: ['personas-club', ruta], queryFn: ({ signal }) => api.get<Persona[]>(ruta, signal) });
  const cambiar = useCargo(club.id);
  const [agregando, setAgregando] = useState(false);
  const [quitando, setQuitando] = useState<Persona | null>(null);
  const gestiono = club.puedoGestionar && cargo !== 'seguidores';
  return (
    <section className="grupo">
      <header><h2>{titulo}</h2>{gestiono && <Boton onClick={() => setAgregando(true)}><UserPlus aria-hidden="true" />Agregar</Boton>}</header>
      <Consulta de={personas}>
        {(lista) => lista.length ? <>{lista.map((p) => (
          <FilaPersona key={p.id} persona={p}>
            {gestiono && <button type="button" className="icono" aria-label={`Quitar a ${p.username}`} onClick={() => setQuitando(p)}><X /></button>}
          </FilaPersona>
        ))}</> : <p className="nota">Nadie todavía.</p>}
      </Consulta>
      {cargo !== 'seguidores' && (
        <>
          <Agregar club={club} cargo={cargo} abierto={agregando} cerrar={() => setAgregando(false)} />
          <Confirmar titulo={`¿Quitar a ${quitando?.username}?`} detalle={`Dejará de figurar en ${titulo.toLowerCase()} de ${club.nombre}.`} accion="Quitar"
            abierto={quitando !== null} cerrar={() => setQuitando(null)} alConfirmar={() => cambiar.mutateAsync({ usuarioId: quitando!.id, cargo, quitar: true })} />
        </>
      )}
    </section>
  );
}

function FichaClub({ club }: { club: Club }) {
  useTitulo(club.nombre);
  const yo = useYo();
  const cache = useQueryClient();
  const avisar = useAviso();
  const navegar = useNavigate();
  const [ver, setVer] = useState<'publicaciones' | 'personas'>('publicaciones');
  const [borrando, setBorrando] = useState(false);
  const eventos = usePublicaciones({ clubId: club.id });
  const logo = useMutation({
    mutationFn: (imagen: File) => api.put<Club>(`/clubes/${club.id}/logo`, soloImagen(imagen)),
    onSuccess: (nuevo) => {
      cache.setQueryData(['club', club.id], nuevo);
      ['clubes', 'clubes-de', 'publicaciones'].forEach((clave) => cache.invalidateQueries({ queryKey: [clave] }));
      avisar('Logo actualizado');
    },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  return (
    <>
      <section className="perfil">
        <Avatar de={club} tamano={104} />
        <div>
          <h2 className="titulo">{club.nombre}</h2>
          <p className="nota">{cuantos(club.seguidores, 'seguidor', 'seguidores')} · <a href={`mailto:${club.email}`}><Mail aria-hidden="true" />{club.email}</a></p>
          <div className="acciones">
            <BotonSeguir club={club} />
            {club.puedoGestionar && <Link className="boton suave" to={`/nuevo/evento?club=${club.id}`}>Publicar evento</Link>}
            {club.puedoGestionar && <BotonImagen cargando={logo.isPending} alElegir={(i) => logo.mutate(i)}>Cambiar logo</BotonImagen>}
            {yo.rol === 'ADMINISTRADOR' && <Boton variante="texto" onClick={() => setBorrando(true)}><Trash2 aria-hidden="true" />Eliminar club</Boton>}
          </div>
        </div>
        <p className="descripcion">{club.descripcion}</p>
      </section>
      <Pestanas etiqueta="Secciones" activa={ver} opciones={[['publicaciones', 'Publicaciones'], ['personas', 'Personas']]} cambiar={setVer} />
      {ver === 'publicaciones' ? (
        <ListaInfinita lista={eventos} className="feed" vacio={<Vacio titulo="Este club aún no publica eventos" />}>{(p) => <Tarjeta key={p.id} p={p} />}</ListaInfinita>
      ) : (
        <>
          <Grupo club={club} cargo="directiva" titulo="Directiva" />
          <Grupo club={club} cargo="miembros" titulo="Miembros" />
          <Grupo club={club} cargo="seguidores" titulo="Seguidores" />
        </>
      )}
      <Confirmar titulo={`¿Eliminar ${club.nombre}?`} detalle="Se borran también todos sus eventos. No se puede deshacer." accion="Eliminar club" abierto={borrando} cerrar={() => setBorrando(false)}
        alConfirmar={async () => {
          await api.borrar(`/admin/clubes/${club.id}`);
          navegar('/clubes', { replace: true });
          void cache.invalidateQueries();
          avisar('Club eliminado');
        }} />
    </>
  );
}

export function ClubPagina({ id }: { id: number }) {
  return <><Encabezado titulo="Club" volver /><Consulta de={useClub(id)}>{(c) => <FichaClub club={c} />}</Consulta></>;
}
