export interface EventoSse {
  nombre: string;
  datos: string;
}

/** Separa los eventos completos de un flujo SSE y devuelve lo que quedó a medias. */
export function leerEventos(texto: string): { eventos: EventoSse[]; resto: string } {
  const bloques = texto.replaceAll('\r\n', '\n').split('\n\n');
  const resto = bloques.pop() ?? '';
  const eventos = bloques.flatMap((bloque) => {
    let nombre = 'message';
    const datos: string[] = [];
    for (const linea of bloque.split('\n')) {
      if (linea.startsWith('event:')) nombre = linea.slice(6).trim();
      else if (linea.startsWith('data:')) datos.push(linea.slice(5).trimStart());
    }
    return datos.length ? [{ nombre, datos: datos.join('\n') }] : [];
  });
  return { eventos, resto };
}
