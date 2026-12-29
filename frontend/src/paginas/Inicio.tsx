import { X } from 'lucide-react';
import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router';
import { usePublicaciones } from '../api/consultas';
import type { Tipo } from '../api/tipos';
import { ETIQUETAS, nombreDe } from '../texto';
import { Encabezado, useDemorado, useTitulo, Vacio } from '../ui/basicos';
import { Buscador, ListaInfinita, Pestanas } from '../ui/listas';
import { Tarjeta } from '../ui/Tarjeta';

const TITULOS = { EVENTO: 'Eventos', PROYECTO: 'Proyectos' };
const FILTROS = {
  EVENTO: [['PROXIMOS', 'Próximos'], ['PASADOS', 'Pasados'], ['', 'Todos']],
  PROYECTO: [['ACTIVO', 'Abiertos'], ['CERRADO', 'Cerrados'], ['', 'Todos']],
} as const;

/** El feed. Con {@code tipo} muestra solo eventos o proyectos. Los filtros viven en la URL para poder compartirlos. */
export function Inicio({ tipo }: { tipo?: Tipo }) {
  const [params, setParams] = useSearchParams();
  const [texto, setTexto] = useState(params.get('q') ?? '');
  const q = useDemorado(texto.trim());
  const etiqueta = params.get('etiqueta') ?? '';
  const filtro = params.get('ver') ?? (tipo ? FILTROS[tipo][0][0] : '');
  useTitulo(tipo ? TITULOS[tipo] : 'Inicio');

  const cambiar = (clave: string, valor: string | null) => setParams((previos) => {
    const nuevos = new URLSearchParams(previos);
    if (valor === null) nuevos.delete(clave);
    else nuevos.set(clave, valor);
    return nuevos;
  }, { replace: true });

  useEffect(() => {
    if (q !== (params.get('q') ?? '')) cambiar('q', q || null);
    // Solo reacciona a lo que se escribe; el resto de la URL no debe reiniciarlo.
  }, [q]);

  const lista = usePublicaciones({
    tipo, q, etiqueta,
    cuando: tipo === 'EVENTO' ? filtro : undefined,
    estado: tipo === 'PROYECTO' ? filtro : undefined,
  });
  const filtrando = !!(q || etiqueta);
  return (
    <>
      {tipo ? <Encabezado titulo={TITULOS[tipo]} /> : <h1 className="oculto">Inicio</h1>}
      <div className="filtros">
        <Buscador valor={texto} cambiar={setTexto} texto={tipo ? `Buscar ${TITULOS[tipo].toLowerCase()}` : 'Buscar eventos y proyectos'} />
        <select aria-label="Filtrar por etiqueta" value={etiqueta} onChange={(e) => cambiar('etiqueta', e.target.value || null)}>
          <option value="">Todas las etiquetas</option>
          {ETIQUETAS.map((e) => <option key={e} value={e}>{nombreDe(e)}</option>)}
        </select>
        {tipo && <Pestanas<string> etiqueta="Mostrar" activa={filtro} opciones={FILTROS[tipo]} cambiar={(v) => cambiar('ver', v)} />}
        {etiqueta && <button type="button" className="ficha" onClick={() => cambiar('etiqueta', null)}>#{nombreDe(etiqueta)}<X aria-label="Quitar filtro" /></button>}
      </div>
      <ListaInfinita lista={lista} className="feed" vacio={
        <Vacio titulo={filtrando ? 'Nada coincide con tu búsqueda' : 'Todavía no hay publicaciones aquí'}>
          {filtrando && <p>Prueba con otra palabra o quita la etiqueta.</p>}
        </Vacio>
      }>
        {(p) => <Tarjeta key={p.id} p={p} />}
      </ListaInfinita>
    </>
  );
}
