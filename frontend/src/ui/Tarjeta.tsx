import { CalendarCheck, CalendarPlus, Clock, Heart, MapPin, MessageCircle, Users } from 'lucide-react';
import { Link } from 'react-router';
import { mensajeDe } from '../api/cliente';
import { useAsistencia, useMeGusta } from '../api/consultas';
import type { Publicacion } from '../api/tipos';
import { cuantos, diaCorto, fecha, fechaDeDia, haceCuanto, hora, nombreDe } from '../texto';
import { Afiche } from './Afiche';
import { Avatar, Boton, useAviso } from './basicos';

export const yaPaso = (p: Publicacion) => !!p.evento && fecha(p.evento.fecha).getTime() < Date.now();

export function Autoria({ p }: { p: Publicacion }) {
  const club = p.evento?.club;
  const ruta = club ? `/clubes/${club.id}` : `/personas/${p.autor.id}`;
  return (
    <div className="autoria">
      <Link to={ruta} tabIndex={-1} aria-hidden="true"><Avatar de={club ?? p.autor} tamano={40} /></Link>
      <div>
        <Link to={ruta}><b>{club?.nombre ?? p.autor.username}</b></Link>
        <small>
          {club && <><Link to={`/personas/${p.autor.id}`}>{p.autor.username}</Link> · </>}
          <time dateTime={p.publicadaEn}>{haceCuanto(p.publicadaEn)}</time>
          {p.modificadaEn && ' · editado'}
        </small>
      </div>
    </div>
  );
}

export function Detalles({ p, sinFecha }: { p: Publicacion; sinFecha?: boolean }) {
  if (p.evento) {
    const cuando = fecha(p.evento.fecha);
    return (
      <ul className="detalles">
        {!sinFecha && <li><Clock aria-hidden="true" />{diaCorto(cuando)}, {hora(cuando)}</li>}
        <li><MapPin aria-hidden="true" />{p.evento.lugar}</li>
      </ul>
    );
  }
  const proyecto = p.proyecto!;
  return (
    <ul className="detalles">
      <li><Users aria-hidden="true" />Busca {cuantos(proyecto.capacidad, 'persona', 'personas')}</li>
      {proyecto.cierre && <li><Clock aria-hidden="true" />{proyecto.estado === 'CERRADO' ? 'Cerró' : 'Cierra'} el {fechaDeDia(proyecto.cierre)}</li>}
    </ul>
  );
}

export function EstadoPublicacion({ p }: { p: Publicacion }) {
  const { proyecto } = p;
  if (yaPaso(p)) return <span className="sello">Ya pasó</span>;
  if (!proyecto) return null;
  if (proyecto.revision === 'PENDIENTE') return <span className="sello amarillo">En revisión</span>;
  if (proyecto.revision === 'RECHAZADO') return <span className="sello rosa">Necesita cambios</span>;
  if (proyecto.estado === 'ACTIVO') return null;
  return <span className="sello">{proyecto.estado === 'CERRADO' ? 'Cerrado' : 'En pausa'}</span>;
}

export function Reacciones({ p }: { p: Publicacion }) {
  const avisar = useAviso();
  const meGusta = useMeGusta();
  const asistencia = useAsistencia();
  const fallar = { onError: (e: unknown) => avisar(mensajeDe(e), true) };
  return (
    <div className="reacciones">
      <button type="button" className="reaccion" aria-pressed={p.leDiMeGusta} disabled={meGusta.isPending} onClick={() => meGusta.mutate(p, fallar)} aria-label={`Me gusta, ${p.meGusta}`}>
        <Heart aria-hidden="true" />{p.meGusta}
      </button>
      <Link className="reaccion" to={`/publicacion/${p.id}#comentarios`} aria-label={cuantos(p.comentarios, 'comentario', 'comentarios')}>
        <MessageCircle aria-hidden="true" />{p.comentarios}
      </Link>
      {p.evento && (
        <>
          <span className="asistentes">{cuantos(p.evento.asistentes, yaPaso(p) ? 'asistió' : 'asistirá', yaPaso(p) ? 'asistieron' : 'asistirán')}</span>
          {!yaPaso(p) && (
            <Boton variante={p.evento.asisto ? 'suave' : 'principal'} aria-pressed={p.evento.asisto} disabled={asistencia.isPending}
              onClick={() => asistencia.mutate(p, { ...fallar, onSuccess: (n) => avisar(n.evento?.asisto ? 'Agregado a tu calendario' : 'Quitado de tu calendario') })}>
              {p.evento.asisto ? <><CalendarCheck aria-hidden="true" />Asistirás</> : <><CalendarPlus aria-hidden="true" />Asistir</>}
            </Boton>
          )}
        </>
      )}
    </div>
  );
}

export function Etiquetas({ de }: { de: string[] }) {
  return (
    <div className="etiquetas">
      {de.map((e) => <Link key={e} to={`/inicio?etiqueta=${e}`}>#{nombreDe(e)}</Link>)}
    </div>
  );
}

export function Tarjeta({ p }: { p: Publicacion }) {
  return (
    <article className="tarjeta">
      <Autoria p={p} />
      <Link to={`/publicacion/${p.id}`} className="tarjeta-cuerpo">
        <Afiche publicacion={p} />
        <EstadoPublicacion p={p} />
        <h2>{p.titulo}</h2>
        {p.descripcion && <p className="resumen">{p.descripcion}</p>}
      </Link>
      <Detalles p={p} />
      <Etiquetas de={p.etiquetas} />
      <Reacciones p={p} />
    </article>
  );
}
