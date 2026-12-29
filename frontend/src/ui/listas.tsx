import type { UseInfiniteQueryResult } from '@tanstack/react-query';
import { Search } from 'lucide-react';
import { useEffect, useRef, type ReactNode } from 'react';
import { Link } from 'react-router';
import type { Pagina, Persona } from '../api/tipos';
import { Avatar, Cargando, Fallo } from './basicos';

export function ListaInfinita<T extends { id: number }>({ lista, vacio, children, className }: {
  lista: UseInfiniteQueryResult<{ pages: Pagina<T>[] }>;
  vacio: ReactNode;
  children: (elemento: T) => ReactNode;
  className?: string;
}) {
  const { data, error, hasNextPage, isFetchingNextPage, isFetchNextPageError, fetchNextPage, refetch, isPlaceholderData } = lista;
  const final = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (!hasNextPage || isFetchingNextPage || isFetchNextPageError || !final.current) return;
    const vigia = new IntersectionObserver(([e]) => e?.isIntersecting && fetchNextPage(), { rootMargin: '600px' });
    vigia.observe(final.current);
    return () => vigia.disconnect();
  }, [hasNextPage, isFetchingNextPage, isFetchNextPageError, fetchNextPage]);

  if (!data) return error ? <Fallo error={error} reintentar={() => refetch()} /> : <Cargando />;
  // Si se publica algo mientras se baja por la lista, un elemento puede repetirse entre páginas.
  const elementos = [...new Map(data.pages.flatMap((p) => p.contenido).map((e) => [e.id, e])).values()];
  if (!elementos.length) return vacio;
  return (
    <>
      <div className={className} data-actualizando={isPlaceholderData || undefined}>{elementos.map(children)}</div>
      <div ref={final} />
      {isFetchingNextPage && <Cargando que="Cargando más" />}
      {isFetchNextPageError && <Fallo error={error} reintentar={() => fetchNextPage()} />}
    </>
  );
}

export function Buscador({ valor, cambiar, texto }: { valor: string; cambiar: (v: string) => void; texto: string }) {
  return (
    <label className="buscador">
      <Search aria-hidden="true" />
      <input type="search" value={valor} onChange={(e) => cambiar(e.target.value)} placeholder={texto} aria-label={texto} />
    </label>
  );
}

export function Pestanas<T extends string>({ opciones, activa, cambiar, etiqueta }: {
  opciones: readonly (readonly [T, ReactNode])[]; activa: T; cambiar: (v: T) => void; etiqueta: string;
}) {
  return (
    <div className="pestanas" role="group" aria-label={etiqueta}>
      {opciones.map(([valor, nombre]) => (
        <button key={valor} type="button" aria-pressed={valor === activa} onClick={() => cambiar(valor)}>{nombre}</button>
      ))}
    </div>
  );
}

export function FilaPersona({ persona, detalle, children }: { persona: Persona; detalle?: ReactNode; children?: ReactNode }) {
  return (
    <div className="fila">
      <Link to={`/personas/${persona.id}`} className="fila-enlace">
        <Avatar de={persona} tamano={44} />
        <span>
          <b>{persona.username}</b>
          {detalle && <small>{detalle}</small>}
        </span>
      </Link>
      {children}
    </div>
  );
}

