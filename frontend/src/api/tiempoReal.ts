import { useQueryClient } from '@tanstack/react-query';
import { useEffect } from 'react';
import { pedir } from './cliente';
import { leerEventos } from './sse';

/**
 * Mantiene abierto el canal de avisos y refresca lo que cambió. Se usa fetch y no EventSource
 * porque EventSource no permite enviar el encabezado Authorization.
 *
 * Solo escucha mientras la pestaña está visible: el navegador permite pocas conexiones por sitio,
 * y varias pestañas ocultas las agotarían. Al volver se pide lo que haya llegado entretanto.
 */
export function useTiempoReal() {
  const cache = useQueryClient();
  useEffect(() => {
    let control: AbortController | null = null;
    let yaEscucho = false;

    const refrescar = (nombre: string) => {
      const claves = nombre === 'mensaje' ? [['chats'], ['mensajes']] : [['notificaciones']];
      claves.forEach((queryKey) => cache.invalidateQueries({ queryKey }));
    };

    async function escuchar(signal: AbortSignal) {
      let espera = 1000;
      while (!signal.aborted) {
        try {
          const respuesta = await pedir('/tiempo-real', { signal, headers: { Accept: 'text/event-stream' } });
          const lector = respuesta.body!.pipeThrough(new TextDecoderStream()).getReader();
          if (yaEscucho) ['mensaje', 'notificacion'].forEach(refrescar);
          yaEscucho = true;
          espera = 1000;
          let pendiente = '';
          for (let trozo = await lector.read(); !trozo.done; trozo = await lector.read()) {
            const { eventos, resto } = leerEventos(pendiente + trozo.value);
            pendiente = resto;
            new Set(eventos.map((e) => e.nombre)).forEach(refrescar);
          }
        } catch {
          // Se reintenta abajo.
        }
        if (signal.aborted) return;
        await new Promise((listo) => setTimeout(listo, espera));
        espera = Math.min(espera * 2, 30_000);
      }
    }

    const segunVisibilidad = () => {
      control?.abort();
      control = null;
      if (document.visibilityState === 'hidden') return;
      control = new AbortController();
      void escuchar(control.signal);
    };
    segunVisibilidad();
    document.addEventListener('visibilitychange', segunVisibilidad);
    return () => {
      document.removeEventListener('visibilitychange', segunVisibilidad);
      control?.abort();
    };
  }, [cache]);
}
