import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Bell, CalendarPlus, CalendarX, CircleCheck, Heart, MessageCircle, PencilLine, ShieldCheck, TriangleAlert, UserCheck, type LucideIcon } from 'lucide-react';
import { useState } from 'react';
import { useNavigate } from 'react-router';
import { api, mensajeDe } from '../api/cliente';
import { useListado, useSinLeer } from '../api/consultas';
import type { Notificacion } from '../api/tipos';
import { haceCuanto } from '../texto';
import { Boton, Encabezado, useAviso, useTitulo, Vacio } from '../ui/basicos';
import { ListaInfinita, Pestanas } from '../ui/listas';

const ICONOS: Record<string, LucideIcon> = {
  ME_GUSTA: Heart, COMENTARIO: MessageCircle, EVENTO_NUEVO: CalendarPlus, EVENTO_EDITADO: PencilLine, EVENTO_CANCELADO: CalendarX,
  ASISTENCIA: UserCheck, PROYECTO_POR_REVISAR: ShieldCheck, PROYECTO_APROBADO: CircleCheck, PROYECTO_RECHAZADO: TriangleAlert,
};

export function Notificaciones() {
  useTitulo('Notificaciones');
  const [ver, setVer] = useState<'todas' | 'sin-leer'>('todas');
  const cache = useQueryClient();
  const navegar = useNavigate();
  const avisar = useAviso();
  const sinLeer = useSinLeer();
  const lista = useListado<Notificacion>('notificaciones', '/notificaciones', { soloSinLeer: ver === 'sin-leer' });
  const marcar = useMutation({
    mutationFn: (id?: number) => api.put(id ? `/notificaciones/${id}/leida` : '/notificaciones/leidas'),
    onSuccess: () => cache.invalidateQueries({ queryKey: ['notificaciones'] }),
    onError: (e) => avisar(mensajeDe(e), true),
  });
  return (
    <>
      <Encabezado titulo="Notificaciones">
        {!!sinLeer.data && <Boton variante="texto" cargando={marcar.isPending} onClick={() => marcar.mutate(undefined)}>Marcar todas como leídas</Boton>}
      </Encabezado>
      <Pestanas etiqueta="Mostrar" activa={ver} opciones={[['todas', 'Todas'], ['sin-leer', `Sin leer${sinLeer.data ? ` (${sinLeer.data})` : ''}`]]} cambiar={setVer} />
      <ListaInfinita lista={lista} className="lista" vacio={<Vacio titulo={ver === 'todas' ? 'Aún no tienes notificaciones' : 'Estás al día'} />}>
        {(n) => {
          const Icono = ICONOS[n.tipo] ?? Bell;
          return (
            <button key={n.id} type="button" className="notificacion" data-nueva={!n.leida || undefined}
              onClick={() => { if (!n.leida) marcar.mutate(n.id); if (n.publicacionId) navegar(`/publicacion/${n.publicacionId}`); }}>
              <Icono aria-hidden="true" />
              <span>{!n.leida && <span className="oculto">Sin leer: </span>}{n.mensaje}</span>
              <time dateTime={n.creadaEn}>{haceCuanto(n.creadaEn)}</time>
            </button>
          );
        }}
      </ListaInfinita>
    </>
  );
}
