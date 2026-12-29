import { useMutation, useQueryClient } from '@tanstack/react-query';
import { MessageCircle, Settings } from 'lucide-react';
import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { api, mensajeDe } from '../api/cliente';
import { useClubesDe, usePerfil, usePublicaciones } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Chat, Club, Perfil, Relacion } from '../api/tipos';
import { Avatar, Boton, Confirmar, Consulta, Encabezado, Texto, useAviso, useTitulo, Vacio } from '../ui/basicos';
import { ListaInfinita } from '../ui/listas';
import { Tarjeta } from '../ui/Tarjeta';
import { useCargo } from './Club';
import { areaDe } from './Personas';

const CARGOS = [['directiva', 'DIRECTIVA', 'directiva'], ['miembros', 'MIEMBRO', 'miembro']] as const;

/** Para la directiva: suma o quita a esta persona de su club sin salir del perfil. */
function GestionEnMiClub({ club, persona, suyas }: { club: Club; persona: Perfil; suyas: Relacion[] }) {
  const cambiar = useCargo(club.id);
  const [quitando, setQuitando] = useState<(typeof CARGOS)[number] | null>(null);
  return (
    <div className="panel">
      <b>{club.nombre}</b>
      <div className="acciones">
        {CARGOS.map((c) => suyas.includes(c[1])
          ? <Boton key={c[0]} onClick={() => setQuitando(c)}>Quitar de {c[0]}</Boton>
          : <Boton key={c[0]} cargando={cambiar.isPending} onClick={() => cambiar.mutate({ usuarioId: persona.id, cargo: c[0] })}>Hacer {c[2]}</Boton>)}
      </div>
      <Confirmar titulo={`¿Quitar a ${persona.username} de ${quitando?.[0]}?`} accion="Quitar" abierto={quitando !== null} cerrar={() => setQuitando(null)}
        alConfirmar={() => cambiar.mutateAsync({ usuarioId: persona.id, cargo: quitando![0], quitar: true })} />
    </div>
  );
}

function Ficha({ p }: { p: Perfil }) {
  useTitulo(p.username);
  const yo = useYo();
  const navegar = useNavigate();
  const avisar = useAviso();
  const cache = useQueryClient();
  const soyYo = yo.id === p.id;
  const publicaciones = usePublicaciones({ autorId: p.id });
  const suyos = useClubesDe(p.id);
  const mios = useClubesDe(yo.id);
  const chatear = useMutation({
    mutationFn: () => api.post<Chat>('/chats', { usuarioId: p.id }),
    onSuccess: async (chat) => { await cache.invalidateQueries({ queryKey: ['chats'] }); navegar(`/chats/${chat.id}`); },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  const gestiono = soyYo ? [] : (mios.data ?? []).filter((c) => c.puedoGestionar);
  return (
    <>
      <section className="perfil">
        <Avatar de={p} tamano={104} />
        <div>
          <h2 className="titulo">{p.username}</h2>
          <p className="nota">{areaDe(p)}</p>
          <div className="acciones">
            {soyYo ? <Link className="boton suave" to="/ajustes"><Settings aria-hidden="true" />Editar perfil</Link>
              : <Boton variante="principal" cargando={chatear.isPending} onClick={() => chatear.mutate()}><MessageCircle aria-hidden="true" />Chatear</Boton>}
          </div>
        </div>
        {p.descripcion && <p className="descripcion"><Texto>{p.descripcion}</Texto></p>}
        {!!suyos.data?.length && (
          <div className="sus-clubes">
            {suyos.data.map((c) => (
              <Link key={c.id} to={`/clubes/${c.id}`}>
                <Avatar de={c} tamano={28} />{c.nombre}
                {c.misRelaciones.includes('DIRECTIVA') ? <span className="sello rosa">Directiva</span> : c.misRelaciones.includes('MIEMBRO') && <span className="sello">Miembro</span>}
              </Link>
            ))}
          </div>
        )}
      </section>
      {gestiono.map((c) => <GestionEnMiClub key={c.id} club={c} persona={p} suyas={suyos.data?.find((s) => s.id === c.id)?.misRelaciones ?? []} />)}
      <h2 className="seccion">Publicaciones</h2>
      <ListaInfinita lista={publicaciones} className="feed" vacio={<Vacio titulo={soyYo ? 'Aún no has publicado nada' : `${p.username} aún no ha publicado nada`} />}>
        {(x) => <Tarjeta key={x.id} p={x} />}
      </ListaInfinita>
    </>
  );
}

export function PersonaPagina({ id }: { id: number }) {
  return <><Encabezado titulo="Perfil" volver /><Consulta de={usePerfil(id)}>{(p) => <Ficha p={p} />}</Consulta></>;
}
