import { useMutation } from '@tanstack/react-query';
import { ArrowLeft, X } from 'lucide-react';
import {
  createContext, use, useCallback, useEffect, useId, useRef, useState,
  type ButtonHTMLAttributes, type ReactElement, type ReactNode, cloneElement,
} from 'react';
import { useLocation, useNavigate } from 'react-router';
import { mensajeDe } from '../api/cliente';
import type { ClubResumen, Persona } from '../api/tipos';
import { partirEnlaces } from '../texto';
import { Pajaro } from './Logo';

export function useTitulo(titulo?: string) {
  useEffect(() => {
    document.title = titulo ? `${titulo} · RedU` : 'RedU';
  }, [titulo]);
}

type PropsBoton = ButtonHTMLAttributes<HTMLButtonElement> & { variante?: 'principal' | 'suave' | 'texto' | 'peligro'; cargando?: boolean };

export function Boton({ variante = 'suave', cargando, children, className = '', disabled, type = 'button', ...resto }: PropsBoton) {
  return (
    <button type={type} className={`boton ${variante} ${className}`} disabled={disabled || cargando} aria-busy={cargando} {...resto}>
      {children}
    </button>
  );
}

const inicial = (nombre: string) => nombre.trim().charAt(0).toUpperCase();

/** Las personas son redondas y los clubes cuadrados, para distinguirlos de un vistazo. */
export function Avatar({ de, tamano = 40 }: { de: Persona | ClubResumen; tamano?: number }) {
  const esClub = 'nombre' in de;
  const nombre = esClub ? de.nombre : de.username;
  const url = esClub ? de.logoUrl : de.fotoUrl;
  const [rota, setRota] = useState<string | null>(null);
  return (
    <span className={`avatar ${esClub ? 'de-club' : ''}`} data-tono={de.id % 4} style={{ width: tamano, height: tamano, fontSize: tamano * 0.42 }} aria-hidden="true">
      {url && url !== rota ? <img src={url} alt="" loading="lazy" onError={() => setRota(url)} /> : inicial(nombre)}
    </span>
  );
}

export function Cargando({ que = 'Cargando' }: { que?: string }) {
  return (
    <div className="cargando" role="status">
      <Pajaro interior="var(--fondo)" />
      <span className="oculto">{que}</span>
    </div>
  );
}

export function Vacio({ titulo, children }: { titulo: string; children?: ReactNode }) {
  return (
    <div className="vacio">
      <Pajaro trazo="var(--linea)" />
      <h2>{titulo}</h2>
      {children}
    </div>
  );
}

export function Fallo({ error, reintentar }: { error: unknown; reintentar?: () => void }) {
  return (
    <div className="vacio" role="alert">
      <h2>{mensajeDe(error)}</h2>
      {reintentar && <Boton onClick={reintentar}>Reintentar</Boton>}
    </div>
  );
}

/** Resuelve los tres estados de una consulta para que ninguna pantalla los olvide. */
export function Consulta<T>({ de, children }: {
  de: { data: T | undefined; error: unknown; refetch: () => unknown };
  children: (datos: T) => ReactNode;
}) {
  if (de.data !== undefined) return children(de.data);
  if (de.error) return <Fallo error={de.error} reintentar={() => de.refetch()} />;
  return <Cargando />;
}

export function Texto({ children }: { children: string }) {
  return (
    <>
      {partirEnlaces(children).map((parte, i) =>
        parte.enlace ? <a key={i} href={parte.enlace} target="_blank" rel="noopener noreferrer nofollow">{parte.texto}</a> : parte.texto,
      )}
    </>
  );
}

export function Campo({ etiqueta, error, ayuda, children }: { etiqueta: string; error?: string; ayuda?: ReactNode; children: ReactElement<Record<string, unknown>> }) {
  const id = useId();
  const describe = error || ayuda ? `${id}-nota` : undefined;
  return (
    <div className="campo">
      <label htmlFor={id}>{etiqueta}</label>
      {cloneElement(children, { id, 'aria-invalid': error ? true : undefined, 'aria-describedby': describe })}
      {(error || ayuda) && <div id={describe} className={error ? 'nota error' : 'nota'}>{error ?? ayuda}</div>}
    </div>
  );
}

export function Dialogo({ titulo, abierto, cerrar, children }: { titulo: string; abierto: boolean; cerrar: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  const id = useId();
  useEffect(() => {
    const dialogo = ref.current;
    if (abierto && !dialogo?.open) dialogo?.showModal();
    if (!abierto && dialogo?.open) dialogo.close();
  }, [abierto]);
  return (
    <dialog ref={ref} aria-labelledby={id} onClose={cerrar} onClick={(e) => e.target === ref.current && cerrar()}>
      {abierto && (
        <div className="dialogo">
          <header>
            <h2 id={id}>{titulo}</h2>
            <button type="button" className="icono" onClick={cerrar} aria-label="Cerrar"><X /></button>
          </header>
          {children}
        </div>
      )}
    </dialog>
  );
}

export function Confirmar({ titulo, detalle, accion, abierto, cerrar, alConfirmar }: {
  titulo: string; detalle?: string; accion: string; abierto: boolean; cerrar: () => void; alConfirmar: () => unknown;
}) {
  const avisar = useAviso();
  const tarea = useMutation({ mutationFn: async () => alConfirmar(), onSuccess: cerrar, onError: (e) => avisar(mensajeDe(e), true) });
  return (
    <Dialogo titulo={titulo} abierto={abierto} cerrar={cerrar}>
      {detalle && <p>{detalle}</p>}
      <div className="acciones">
        <Boton onClick={cerrar}>Cancelar</Boton>
        <Boton variante="peligro" cargando={tarea.isPending} onClick={() => tarea.mutate()}>{accion}</Boton>
      </div>
    </Dialogo>
  );
}

const ContextoAviso = createContext<(mensaje: string, esError?: boolean) => void>(() => {});
export const useAviso = () => use(ContextoAviso);

export function ProveedorAvisos({ children }: { children: ReactNode }) {
  const [aviso, setAviso] = useState<{ mensaje: string; esError: boolean; n: number } | null>(null);
  const avisar = useCallback((mensaje: string, esError = false) => setAviso({ mensaje, esError, n: Date.now() }), []);
  useEffect(() => {
    if (!aviso) return;
    const reloj = setTimeout(() => setAviso(null), aviso.esError ? 7000 : 4000);
    return () => clearTimeout(reloj);
  }, [aviso]);
  return (
    <ContextoAviso value={avisar}>
      {children}
      <div className="avisos" aria-live="polite">
        {aviso && <div key={aviso.n} className={aviso.esError ? 'aviso error' : 'aviso'}>{aviso.mensaje}</div>}
      </div>
    </ContextoAviso>
  );
}

export function Encabezado({ titulo, volver, children }: { titulo: string; volver?: boolean; children?: ReactNode }) {
  const navegar = useNavigate();
  const { key } = useLocation();
  return (
    <header className="encabezado">
      {volver && (
        <button type="button" className="icono" aria-label="Volver" onClick={() => (key === 'default' ? navegar('/inicio') : navegar(-1))}><ArrowLeft /></button>
      )}
      <h1>{titulo}</h1>
      {children}
    </header>
  );
}

/** Espera a que la persona deje de escribir antes de buscar. */
export function useDemorado<T>(valor: T, ms = 250) {
  const [demorado, setDemorado] = useState(valor);
  useEffect(() => {
    const reloj = setTimeout(() => setDemorado(valor), ms);
    return () => clearTimeout(reloj);
  }, [valor, ms]);
  return demorado;
}
