import { useQuery } from '@tanstack/react-query';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router';
import { api, consulta } from '../api/cliente';
import type { Publicacion } from '../api/tipos';
import { comoDia, cuantos, fecha, hora, lunesDe, mesCorto, sumarDias } from '../texto';
import { Boton, Consulta, Encabezado, useTitulo } from '../ui/basicos';

const NOMBRES = ['Lunes', 'Martes', 'Miércoles', 'Jueves', 'Viernes', 'Sábado', 'Domingo'];

export function Calendario() {
  useTitulo('Calendario');
  const [lunes, setLunes] = useState(() => lunesDe(new Date()));
  const domingo = sumarDias(lunes, 6);
  const [desde, hasta] = [comoDia(lunes), comoDia(domingo)];
  const agenda = useQuery({
    queryKey: ['agenda', desde],
    queryFn: ({ signal }) => api.get<Publicacion[]>('/yo/agenda' + consulta({ desde, hasta }), signal),
  });
  const hoy = comoDia(new Date());
  const rango = `${lunes.getDate()} ${lunes.getMonth() === domingo.getMonth() ? '' : `${mesCorto(lunes)} `}al ${domingo.getDate()} ${mesCorto(domingo)} ${domingo.getFullYear()}`;
  return (
    <>
      <Encabezado titulo="Calendario">
        <div className="semana-control">
          <button type="button" className="icono" aria-label="Semana anterior" onClick={() => setLunes(sumarDias(lunes, -7))}><ChevronLeft /></button>
          <Boton onClick={() => setLunes(lunesDe(new Date()))}>Hoy</Boton>
          <button type="button" className="icono" aria-label="Semana siguiente" onClick={() => setLunes(sumarDias(lunes, 7))}><ChevronRight /></button>
        </div>
      </Encabezado>
      <p className="rango" aria-live="polite">{rango}</p>
      <Consulta de={agenda}>
        {(eventos) => (
          <>
            <ol className="semana">
              {NOMBRES.map((nombre, i) => {
                const dia = sumarDias(lunes, i);
                const clave = comoDia(dia);
                const delDia = eventos.filter((e) => e.evento!.fecha.startsWith(clave));
                return (
                  <li key={clave} data-hoy={clave === hoy || undefined} data-libre={!delDia.length || undefined}>
                    <h2><span>{nombre}</span><b>{dia.getDate()}</b></h2>
                    {delDia.map((e) => (
                      <Link key={e.id} to={`/publicacion/${e.id}`}>
                        <time dateTime={e.evento!.fecha}>{hora(fecha(e.evento!.fecha))}</time>
                        <b>{e.titulo}</b>
                        <small>{e.evento!.lugar}</small>
                      </Link>
                    ))}
                  </li>
                );
              })}
            </ol>
            <p className="nota">{eventos.length ? `Asistirás a ${cuantos(eventos.length, 'evento', 'eventos')} esta semana.` : <>No tienes eventos esta semana. <Link to="/eventos">Busca uno</Link> y marca “Asistir” para verlo aquí.</>}</p>
          </>
        )}
      </Consulta>
    </>
  );
}
