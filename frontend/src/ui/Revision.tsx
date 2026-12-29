import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api, mensajeDe } from '../api/cliente';
import { refrescarPublicaciones } from '../api/consultas';
import { useYo } from '../api/sesion';
import type { Publicacion } from '../api/tipos';
import { Boton, Campo, Dialogo, useAviso } from './basicos';

/** Estado de la revisión: explica al autor qué pasa y da a la administración los botones para decidir. */
export function PanelRevision({ p }: { p: Publicacion }) {
  const yo = useYo();
  const cache = useQueryClient();
  const avisar = useAviso();
  const [rechazando, setRechazando] = useState(false);
  const [motivo, setMotivo] = useState('');
  const revisar = useMutation({
    mutationFn: (aprobado: boolean) => api.put(`/admin/proyectos/${p.id}/revision`, { aprobado, motivo: aprobado ? null : motivo.trim() }),
    onSuccess: (_, aprobado) => {
      setRechazando(false);
      avisar(aprobado ? 'Proyecto aprobado. Ya es público.' : 'Le avisamos al autor qué debe corregir.');
      return refrescarPublicaciones(cache);
    },
    onError: (e) => avisar(mensajeDe(e), true),
  });
  const proyecto = p.proyecto;
  if (!proyecto || proyecto.revision === 'APROBADO') return null;
  if (proyecto.revision === 'RECHAZADO') {
    return <div className="panel rosa"><b>Necesita cambios</b><p>{proyecto.motivoRechazo}</p>{p.puedoEditar && <p className="nota">Edita el proyecto y volverá a revisión.</p>}</div>;
  }
  if (yo.rol !== 'ADMINISTRADOR') {
    return <div className="panel"><b>En revisión</b><p>Solo tú puedes verlo por ahora. Te avisaremos cuando la administración lo apruebe.</p></div>;
  }
  return (
    <div className="panel">
      <b>Pendiente de aprobación</b>
      <div className="acciones">
        <Boton variante="principal" cargando={revisar.isPending} onClick={() => revisar.mutate(true)}>Aprobar</Boton>
        <Boton onClick={() => setRechazando(true)}>Pedir cambios</Boton>
      </div>
      <Dialogo titulo="¿Qué debe corregir?" abierto={rechazando} cerrar={() => setRechazando(false)}>
        <form onSubmit={(e) => { e.preventDefault(); revisar.mutate(false); }}>
          <Campo etiqueta="Motivo" ayuda="El autor lo recibirá en sus notificaciones.">
            <textarea required maxLength={200} rows={3} value={motivo} onChange={(e) => setMotivo(e.target.value)} />
          </Campo>
          <div className="acciones"><Boton type="submit" variante="principal" cargando={revisar.isPending} disabled={!motivo.trim()}>Enviar</Boton></div>
        </form>
      </Dialogo>
    </div>
  );
}
