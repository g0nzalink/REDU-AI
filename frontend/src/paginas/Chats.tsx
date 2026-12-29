import { useInfiniteQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Send, SquarePen } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { Link, NavLink, useNavigate, useParams } from 'react-router';
import { api, consulta, mensajeDe } from '../api/cliente';
import { useChats, useListado } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Chat, Mensaje, Perfil } from '../api/tipos';
import { diaLargo, haceCuanto, hora } from '../texto';
import { Avatar, Boton, Cargando, Consulta, Dialogo, Fallo, Texto, useAviso, useDemorado, useTitulo, Vacio } from '../ui/basicos';
import { Buscador, FilaPersona, ListaInfinita } from '../ui/listas';
import { areaDe } from './Personas';

const TANDA = 40;

function Conversacion({ chat }: { chat: Chat }) {
  const yo = useYo();
  const cache = useQueryClient();
  const avisar = useAviso();
  const [texto, setTexto] = useState('');
  const caja = useRef<HTMLDivElement>(null);
  const ruta = `/chats/${chat.id}/mensajes`;
  const consultaMensajes = useInfiniteQuery({
    queryKey: ['mensajes', chat.id],
    queryFn: ({ pageParam, signal }) => api.get<Mensaje[]>(ruta + consulta({ antesDe: pageParam, limite: TANDA }), signal),
    initialPageParam: undefined as number | undefined,
    getNextPageParam: (ultima) => (ultima.length === TANDA ? ultima.at(-1)!.id : undefined),
  });
  // Llegan del más nuevo al más antiguo.
  const mensajes = consultaMensajes.data?.pages.flat().reverse() ?? [];
  const ultimo = mensajes.at(-1)?.id;

  useLayoutEffect(() => { caja.current?.scrollTo(0, caja.current.scrollHeight); }, [ultimo]);

  useEffect(() => {
    if (!chat.sinLeer || !ultimo) return;
    void api.put(`/chats/${chat.id}/leido`).then(() => cache.invalidateQueries({ queryKey: ['chats'] })).catch(() => {});
  }, [chat.id, chat.sinLeer, ultimo, cache]);

  const enviar = useMutation({
    mutationFn: (contenido: string) => api.post(ruta, { contenido }),
    onSuccess: () => Promise.all([['mensajes', chat.id], ['chats']].map((queryKey) => cache.invalidateQueries({ queryKey }))),
    onError: (e, contenido) => { setTexto(contenido); avisar(mensajeDe(e), true); },
  });
  const mandar = () => {
    const contenido = texto.trim();
    if (!contenido || enviar.isPending) return;
    setTexto('');
    enviar.mutate(contenido);
  };
  let diaAnterior = '';
  return (
    <section className="conversacion" aria-label={`Chat con ${chat.con.username}`}>
      <header>
        <Link to="/chats" className="icono" aria-label="Volver a los chats"><ArrowLeft /></Link>
        <Link to={`/personas/${chat.con.id}`}><Avatar de={chat.con} tamano={36} /><b>{chat.con.username}</b></Link>
      </header>
      <div className="mensajes" ref={caja} role="log" tabIndex={0} aria-label="Mensajes">
        {consultaMensajes.isLoading && <Cargando />}
        {consultaMensajes.error && !mensajes.length && <Fallo error={consultaMensajes.error} reintentar={() => consultaMensajes.refetch()} />}
        {consultaMensajes.hasNextPage && <Boton variante="texto" cargando={consultaMensajes.isFetchingNextPage} onClick={() => consultaMensajes.fetchNextPage()}>Ver mensajes anteriores</Boton>}
        {consultaMensajes.data && !mensajes.length && <p className="nota">Saluda a {chat.con.username}.</p>}
        {mensajes.map((m) => {
          const enviado = new Date(m.enviadoEn);
          const dia = diaLargo(enviado);
          const nuevoDia = dia !== diaAnterior;
          diaAnterior = dia;
          return (
            <div key={m.id} className="mensaje-fila">
              {nuevoDia && <div className="dia">{dia}</div>}
              <div className={m.autorId === yo.id ? 'mensaje mio' : 'mensaje'}><p><Texto>{m.contenido}</Texto></p><time dateTime={m.enviadoEn}>{hora(enviado)}</time></div>
            </div>
          );
        })}
      </div>
      <form onSubmit={(e) => { e.preventDefault(); mandar(); }}>
        <textarea rows={1} maxLength={2000} value={texto} onChange={(e) => setTexto(e.target.value)} placeholder="Escribe un mensaje" aria-label="Escribe un mensaje"
          onKeyDown={(e) => { if (e.key === 'Enter' && !e.shiftKey && !e.nativeEvent.isComposing) { e.preventDefault(); mandar(); } }} />
        <Boton type="submit" variante="principal" disabled={!texto.trim()} aria-label="Enviar"><Send aria-hidden="true" /></Boton>
      </form>
    </section>
  );
}

function NuevoChat({ abierto, cerrar }: { abierto: boolean; cerrar: () => void }) {
  const [texto, setTexto] = useState('');
  const yo = useYo();
  const cache = useQueryClient();
  const navegar = useNavigate();
  const avisar = useAviso();
  const personas = useListado<Perfil>('personas', '/usuarios', { q: useDemorado(texto.trim()) });
  const abrir = useMutation({
    mutationFn: (usuarioId: number) => api.post<Chat>('/chats', { usuarioId }),
    onSuccess: async (chat) => { await cache.invalidateQueries({ queryKey: ['chats'] }); cerrar(); navegar(`/chats/${chat.id}`); },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  return (
    <Dialogo titulo="Nuevo chat" abierto={abierto} cerrar={cerrar}>
      <Buscador valor={texto} cambiar={setTexto} texto="¿Con quién quieres hablar?" />
      <ListaInfinita lista={personas} vacio={<p className="nota">No encontramos a nadie.</p>}>
        {(p) => p.id === yo.id ? null : <FilaPersona key={p.id} persona={p} detalle={areaDe(p)}><Boton cargando={abrir.isPending} onClick={() => abrir.mutate(p.id)}>Chatear</Boton></FilaPersona>}
      </ListaInfinita>
    </Dialogo>
  );
}

export function Chats() {
  useTitulo('Chats');
  const id = Number(useParams().id) || null;
  const chats = useChats();
  const yo = useYo();
  const [nuevo, setNuevo] = useState(false);
  return (
    <div className="chats" data-abierto={id ? true : undefined}>
      <section className="chats-lista" aria-label="Conversaciones">
        <header><h1>Chats</h1><button type="button" className="icono" aria-label="Nuevo chat" onClick={() => setNuevo(true)}><SquarePen /></button></header>
        <Consulta de={chats}>
          {(lista) => lista.length ? <>{lista.map((c) => (
            <NavLink key={c.id} to={`/chats/${c.id}`}>
              <Avatar de={c.con} tamano={44} />
              <span><b>{c.con.username}</b><small>{c.ultimoMensaje ? (c.ultimoMensaje.autorId === yo.id ? 'Tú: ' : '') + c.ultimoMensaje.contenido : 'Sin mensajes todavía'}</small></span>
              <span className="lado">{c.ultimoMensaje && <time dateTime={c.ultimoMensaje.enviadoEn}>{haceCuanto(c.ultimoMensaje.enviadoEn).replace('hace ', '')}</time>}{c.sinLeer > 0 && <span className="pendientes">{c.sinLeer}<span className="oculto"> sin leer</span></span>}</span>
            </NavLink>
          ))}</> : <Vacio titulo="Aún no tienes chats"><Boton variante="principal" onClick={() => setNuevo(true)}>Empezar uno</Boton></Vacio>}
        </Consulta>
      </section>
      {id && chats.data ? (
        chats.data.some((c) => c.id === id) ? <Conversacion key={id} chat={chats.data.find((c) => c.id === id)!} /> : <Vacio titulo="Este chat no existe"><Link to="/chats">Volver a los chats</Link></Vacio>
      ) : <div className="chats-hueco">{chats.data?.length ? <Vacio titulo="Elige una conversación" /> : null}</div>}
      <NuevoChat abierto={nuevo} cerrar={() => setNuevo(false)} />
    </div>
  );
}
