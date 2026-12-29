import { useMutation, useQueryClient } from '@tanstack/react-query';
import { X } from 'lucide-react';
import { useId, useState, type FormEvent } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { api, ErrorApi, formulario, mensajeDe } from '../api/cliente';
import { refrescarPublicaciones, useClubes, useClubesDe, usePublicacion } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { ClubResumen, EstadoProyecto, Publicacion, Tipo } from '../api/tipos';
import { comoDia, ETIQUETAS, nombreDe, sinTildes, sumarDias } from '../texto';
import { Boton, Campo, Consulta, Encabezado, useAviso, useTitulo, Vacio } from '../ui/basicos';
import { BotonImagen, useVistaPrevia } from '../ui/imagen';

const MAXIMO = 8;

function SelectorEtiquetas({ elegidas, cambiar, error }: { elegidas: string[]; cambiar: (e: string[]) => void; error?: string }) {
  const [q, setQ] = useState('');
  const id = useId();
  const buscado = sinTildes(q.trim()).toLowerCase();
  const sugeridas = ETIQUETAS.filter((e) => !elegidas.includes(e) && sinTildes(nombreDe(e)).toLowerCase().includes(buscado)).slice(0, 12);
  const lleno = elegidas.length >= MAXIMO;
  const agregar = (e: string) => { cambiar([...elegidas, e]); setQ(''); };
  return (
    <div className="campo">
      <label htmlFor={id}>Etiquetas <small>({elegidas.length} de {MAXIMO})</small></label>
      {elegidas.length > 0 && (
        <div className="fichas">
          {elegidas.map((e) => <button key={e} type="button" className="ficha" onClick={() => cambiar(elegidas.filter((x) => x !== e))}>{nombreDe(e)}<X aria-label="Quitar" /></button>)}
        </div>
      )}
      {!lleno && (
        <>
          <input id={id} value={q} onChange={(e) => setQ(e.target.value)} placeholder="Busca una etiqueta"
            onKeyDown={(e) => { if (e.key === 'Enter') { e.preventDefault(); if (sugeridas[0] && buscado) agregar(sugeridas[0]); } }} />
          <div className="fichas">
            {sugeridas.map((e) => <button key={e} type="button" className="ficha suave" onClick={() => agregar(e)}>{nombreDe(e)}</button>)}
          </div>
        </>
      )}
      {error && <div className="nota error">{error}</div>}
    </div>
  );
}

function Formulario({ tipo, original, clubes }: { tipo: Tipo; original?: Publicacion; clubes?: ClubResumen[] }) {
  const cache = useQueryClient();
  const navegar = useNavigate();
  const avisar = useAviso();
  const yo = useYo();
  const [params] = useSearchParams();
  const esEvento = tipo === 'EVENTO';
  const inicialClub = original?.evento?.club.id ?? (Number(params.get('club')) || (clubes?.length === 1 ? clubes[0]!.id : 0));
  const [d, setD] = useState({
    clubId: inicialClub,
    titulo: original?.titulo ?? '',
    descripcion: original?.descripcion ?? '',
    etiquetas: original?.etiquetas ?? [],
    fecha: original?.evento?.fecha.slice(0, 16) ?? '',
    lugar: original?.evento?.lugar ?? '',
    capacidad: String(original?.proyecto?.capacidad ?? 3),
    estado: (original?.proyecto?.estado ?? 'ACTIVO') as EstadoProyecto,
    cierre: original?.proyecto?.cierre ?? '',
  });
  const [imagen, setImagen] = useState<File | null>(null);
  const [faltanEtiquetas, setFaltanEtiquetas] = useState(false);
  const vista = useVistaPrevia(imagen) ?? original?.imagenUrl;
  const poner = <K extends keyof typeof d>(campo: K, valor: (typeof d)[K]) => setD({ ...d, [campo]: valor });

  const guardar = useMutation({
    mutationFn: () => {
      const comunes = { titulo: d.titulo, descripcion: d.descripcion, etiquetas: d.etiquetas };
      const datos = esEvento
        ? { ...comunes, clubId: d.clubId, fecha: d.fecha, lugar: d.lugar }
        : { ...comunes, capacidad: Number(d.capacidad), estado: d.estado, cierre: d.cierre || null };
      const ruta = esEvento ? '/eventos' : '/proyectos';
      const cuerpo = formulario(datos, imagen);
      return original ? api.put<Publicacion>(`${ruta}/${original.id}`, cuerpo) : api.post<Publicacion>(ruta, cuerpo);
    },
    onSuccess: (p) => {
      cache.setQueryData(['publicacion', p.id], p);
      void refrescarPublicaciones(cache);
      avisar(p.proyecto?.revision === 'PENDIENTE' ? 'Enviado a revisión' : original ? 'Cambios guardados' : 'Publicado');
      navegar(`/publicacion/${p.id}`, { replace: true });
    },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  const errores = guardar.error instanceof ErrorApi ? guardar.error.campos : {};
  const enviar = (e: FormEvent) => {
    e.preventDefault();
    setFaltanEtiquetas(!d.etiquetas.length);
    if (d.etiquetas.length) guardar.mutate();
  };
  const manana = comoDia(sumarDias(new Date(), 1));
  return (
    <form className="formulario" onSubmit={enviar}>
      {!esEvento && yo.rol !== 'ADMINISTRADOR' && (
        <p className="panel">{original?.proyecto?.revision === 'APROBADO'
          ? 'Si cambias el título, la descripción, las etiquetas o la imagen, el proyecto volverá a revisión.'
          : 'La administración revisa cada proyecto antes de publicarlo. Te avisaremos cuando lo apruebe.'}</p>
      )}
      {esEvento && !original && (
        <Campo etiqueta="Club que organiza" error={errores.clubId}>
          <select required value={d.clubId || ''} onChange={(e) => poner('clubId', Number(e.target.value))}>
            <option value="" disabled>Elige un club</option>
            {clubes?.map((c) => <option key={c.id} value={c.id}>{c.nombre}</option>)}
          </select>
        </Campo>
      )}
      <Campo etiqueta="Título" error={errores.titulo}>
        <input required maxLength={120} value={d.titulo} onChange={(e) => poner('titulo', e.target.value)} />
      </Campo>
      <Campo etiqueta="Descripción" error={errores.descripcion} ayuda={esEvento ? 'Qué van a hacer y qué hay que llevar. Los enlaces se activan solos.' : 'Qué quieres lograr, qué ya tienes y a quién buscas.'}>
        <textarea rows={6} maxLength={5000} value={d.descripcion} onChange={(e) => poner('descripcion', e.target.value)} />
      </Campo>
      <div className="pareja">
        {esEvento ? (
          <>
            <Campo etiqueta="Fecha y hora" error={errores.fecha}>
              <input type="datetime-local" required min={original ? undefined : `${comoDia(new Date())}T00:00`} value={d.fecha} onChange={(e) => poner('fecha', e.target.value)} />
            </Campo>
            <Campo etiqueta="Lugar" error={errores.lugar}>
              <input required maxLength={160} value={d.lugar} onChange={(e) => poner('lugar', e.target.value)} />
            </Campo>
          </>
        ) : (
          <>
            <Campo etiqueta="¿Cuántas personas buscas?" error={errores.capacidad}>
              <input type="number" required min={1} max={500} value={d.capacidad} onChange={(e) => poner('capacidad', e.target.value)} />
            </Campo>
            <Campo etiqueta="Cierre de la convocatoria (opcional)" error={errores.cierre}>
              <input type="date" min={original ? undefined : manana} value={d.cierre} onChange={(e) => poner('cierre', e.target.value)} />
            </Campo>
          </>
        )}
      </div>
      {!esEvento && original && (
        <Campo etiqueta="Estado">
          <select value={d.estado} onChange={(e) => poner('estado', e.target.value as EstadoProyecto)}>
            <option value="ACTIVO">Abierto: busca gente</option>
            <option value="INACTIVO">En pausa</option>
            <option value="CERRADO">Cerrado</option>
          </select>
        </Campo>
      )}
      <SelectorEtiquetas elegidas={d.etiquetas} cambiar={(e) => { poner('etiquetas', e); setFaltanEtiquetas(false); }} error={errores.etiquetas ?? (faltanEtiquetas ? 'Elige al menos una etiqueta.' : undefined)} />
      <div className="campo">
        <span>Imagen (opcional)</span>
        {vista && <img className="vista-previa" src={vista} alt="Vista previa" />}
        <div className="acciones">
          <BotonImagen alElegir={setImagen}>{vista ? 'Cambiar imagen' : 'Agregar imagen'}</BotonImagen>
          {imagen && <Boton variante="texto" onClick={() => setImagen(null)}>Quitar</Boton>}
        </div>
        {esEvento && !vista && <div className="nota">Sin imagen, tu evento tendrá un afiche generado por RedU.</div>}
      </div>
      <div className="acciones finales">
        <Boton onClick={() => navegar(-1)}>Cancelar</Boton>
        <Boton type="submit" variante="principal" cargando={guardar.isPending}>{original ? 'Guardar cambios' : esEvento ? 'Publicar evento' : yo.rol === 'ADMINISTRADOR' ? 'Publicar proyecto' : 'Enviar a revisión'}</Boton>
      </div>
    </form>
  );
}

export function NuevoEvento() {
  useTitulo('Nuevo evento');
  const yo = useYo();
  const esAdmin = yo.rol === 'ADMINISTRADOR';
  const todos = useClubes();
  const mios = useClubesDe(yo.id);
  return (
    <>
      <Encabezado titulo="Nuevo evento" volver />
      <Consulta de={esAdmin ? todos : mios}>
        {(clubes) => {
          const gestionados = clubes.filter((c) => c.puedoGestionar);
          return gestionados.length ? <Formulario tipo="EVENTO" clubes={gestionados} />
            : <Vacio titulo="Solo la directiva publica eventos"><p>Pide a la directiva de tu club que te agregue.</p></Vacio>;
        }}
      </Consulta>
    </>
  );
}

export function NuevoProyecto() {
  useTitulo('Nuevo proyecto');
  return <><Encabezado titulo="Nuevo proyecto" volver /><Formulario tipo="PROYECTO" /></>;
}

export function EditarPublicacion({ id }: { id: number }) {
  useTitulo('Editar');
  const publicacion = usePublicacion(id);
  return (
    <>
      <Encabezado titulo="Editar" volver />
      <Consulta de={publicacion}>
        {(p) => (p.puedoEditar ? <Formulario tipo={p.tipo} original={p} /> : <Vacio titulo="No tienes permiso para editar esto" />)}
      </Consulta>
    </>
  );
}
