import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Pencil, Send, Trash2 } from 'lucide-react';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router';
import { api, mensajeDe } from '../api/cliente';
import { refrescarPublicaciones, reemplazar, useListado, usePublicacion } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Comentario, Persona, Publicacion } from '../api/tipos';
import { cuantos, diaLargo, fecha, haceCuanto, hora } from '../texto';
import { Afiche } from '../ui/Afiche';
import { Avatar, Boton, Confirmar, Consulta, Dialogo, Encabezado, Texto, useAviso, useTitulo } from '../ui/basicos';
import { FilaPersona, ListaInfinita } from '../ui/listas';
import { PanelRevision } from '../ui/Revision';
import { Autoria, Detalles, EstadoPublicacion, Etiquetas, Reacciones } from '../ui/Tarjeta';

function Comentarios({ p }: { p: Publicacion }) {
  const cache = useQueryClient();
  const avisar = useAviso();
  const yo = useYo();
  const [texto, setTexto] = useState('');
  const seccion = useRef<HTMLElement>(null);
  const { hash } = useLocation();
  const ruta = `/publicaciones/${p.id}/comentarios`;
  const lista = useListado<Comentario>('comentarios', ruta);
  const comentar = useMutation({
    mutationFn: () => api.post(ruta, { contenido: texto.trim() }),
    onSuccess: () => {
      setTexto('');
      reemplazar(cache, p.id, (x) => ({ ...x, comentarios: x.comentarios + 1 }));
      return cache.invalidateQueries({ queryKey: ['comentarios', ruta] });
    },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  useEffect(() => { if (hash === '#comentarios') seccion.current?.scrollIntoView(); }, [hash]);
  return (
    <section id="comentarios" ref={seccion} className="comentarios">
      <h2>{p.comentarios ? cuantos(p.comentarios, 'comentario', 'comentarios') : 'Comentarios'}</h2>
      <form className="redactar" onSubmit={(e: FormEvent) => { e.preventDefault(); if (texto.trim()) comentar.mutate(); }}>
        <Avatar de={yo} tamano={36} />
        <textarea aria-label="Escribe un comentario" placeholder="Escribe un comentario" rows={1} maxLength={1000} value={texto} onChange={(e) => setTexto(e.target.value)} />
        <Boton type="submit" variante="principal" cargando={comentar.isPending} disabled={!texto.trim()} aria-label="Comentar"><Send aria-hidden="true" /></Boton>
      </form>
      <ListaInfinita lista={lista} vacio={<p className="nota">Nadie ha comentado todavía. Empieza tú.</p>}>
        {(c) => (
          <article key={c.id} className="comentario">
            <Link to={`/personas/${c.autor.id}`} tabIndex={-1} aria-hidden="true"><Avatar de={c.autor} tamano={36} /></Link>
            <div>
              <header>
                <Link to={`/personas/${c.autor.id}`}><b>{c.autor.username}</b></Link>
                {(c.cargo === 'DIRECTIVA' || c.cargo === 'MIEMBRO') && <span className={c.cargo === 'DIRECTIVA' ? 'sello rosa' : 'sello'}>{c.cargo === 'DIRECTIVA' ? 'Directiva' : 'Miembro'}</span>}
                <time dateTime={c.creadoEn}>{haceCuanto(c.creadoEn)}</time>
              </header>
              <p><Texto>{c.contenido}</Texto></p>
            </div>
          </article>
        )}
      </ListaInfinita>
    </section>
  );
}

function Quienes({ titulo, clave, ruta, abierto, cerrar }: { titulo: string; clave: string; ruta: string; abierto: boolean; cerrar: () => void }) {
  const personas = useQuery({ queryKey: [clave, ruta], queryFn: ({ signal }) => api.get<Persona[]>(ruta, signal), enabled: abierto });
  return (
    <Dialogo titulo={titulo} abierto={abierto} cerrar={cerrar}>
      <Consulta de={personas}>{(lista) => (lista.length ? <>{lista.map((p) => <FilaPersona key={p.id} persona={p} />)}</> : <p className="nota">Nadie todavía.</p>)}</Consulta>
    </Dialogo>
  );
}

function Detalle({ p }: { p: Publicacion }) {
  useTitulo(p.titulo);
  const navegar = useNavigate();
  const cache = useQueryClient();
  const avisar = useAviso();
  const [borrando, setBorrando] = useState(false);
  const [quienes, setQuienes] = useState<'asistentes' | 'me-gusta' | null>(null);
  return (
    <>
      <article className="detalle">
        <Autoria p={p} />
        <PanelRevision p={p} />
        <Afiche publicacion={p} />
        <EstadoPublicacion p={p} />
        <h2 className="titulo">{p.titulo}</h2>
        {p.evento && <p className="cuando">{diaLargo(fecha(p.evento.fecha))}, {hora(fecha(p.evento.fecha))}</p>}
        <Detalles p={p} sinFecha />
        {p.descripcion && <p className="descripcion"><Texto>{p.descripcion}</Texto></p>}
        <Etiquetas de={p.etiquetas} />
        <Reacciones p={p} />
        <div className="acciones">
          {p.evento && <Boton variante="texto" onClick={() => setQuienes('asistentes')}>Ver asistentes</Boton>}
          <Boton variante="texto" onClick={() => setQuienes('me-gusta')}>Ver me gusta</Boton>
          {p.puedoEditar && <Link className="boton texto" to={`/publicacion/${p.id}/editar`}><Pencil aria-hidden="true" />Editar</Link>}
          {p.puedoEliminar && <Boton variante="texto" onClick={() => setBorrando(true)}><Trash2 aria-hidden="true" />Eliminar</Boton>}
        </div>
      </article>
      <Comentarios p={p} />
      <Quienes titulo="Asistentes" clave="asistentes" ruta={`/eventos/${p.id}/asistentes`} abierto={quienes === 'asistentes'} cerrar={() => setQuienes(null)} />
      <Quienes titulo="Me gusta" clave="quienes" ruta={`/publicaciones/${p.id}/me-gusta`} abierto={quienes === 'me-gusta'} cerrar={() => setQuienes(null)} />
      <Confirmar titulo="¿Eliminar esta publicación?" accion="Eliminar" abierto={borrando} cerrar={() => setBorrando(false)}
        detalle={p.evento ? 'Avisaremos a quienes iban a asistir. No se puede deshacer.' : 'También se borran sus comentarios. No se puede deshacer.'}
        alConfirmar={async () => {
          await api.borrar(`/publicaciones/${p.id}`);
          navegar(p.evento ? '/eventos' : '/proyectos', { replace: true });
          cache.removeQueries({ queryKey: ['publicacion', p.id] });
          void refrescarPublicaciones(cache);
          avisar('Publicación eliminada');
        }} />
    </>
  );
}

export function PublicacionPagina({ id }: { id: number }) {
  const publicacion = usePublicacion(id);
  return (
    <>
      <Encabezado titulo={publicacion.data?.evento ? 'Evento' : 'Proyecto'} volver />
      <Consulta de={publicacion}>{(p) => <Detalle p={p} />}</Consulta>
    </>
  );
}
