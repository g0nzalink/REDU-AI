import { useState } from 'react';
import { Link } from 'react-router';
import { mensajeDe } from '../api/cliente';
import { useClubes, useSeguir } from '../api/consultas';
import type { Club } from '../api/tipos';
import { cuantos } from '../texto';
import { Avatar, Boton, Consulta, Encabezado, useAviso, useDemorado, useTitulo, Vacio } from '../ui/basicos';
import { Buscador } from '../ui/listas';

export function BotonSeguir({ club }: { club: Club }) {
  const seguir = useSeguir();
  const avisar = useAviso();
  const sigo = club.misRelaciones.includes('SEGUIDOR');
  return (
    <Boton variante={sigo ? 'suave' : 'principal'} aria-pressed={sigo} cargando={seguir.isPending} onClick={() => seguir.mutate(club, { onError: (e) => avisar(mensajeDe(e), true) })}>
      {sigo ? 'Siguiendo' : 'Seguir'}
    </Boton>
  );
}

export function Clubes() {
  useTitulo('Clubes');
  const [texto, setTexto] = useState('');
  const clubes = useClubes(useDemorado(texto.trim()));
  return (
    <>
      <Encabezado titulo="Clubes" />
      <div className="filtros"><Buscador valor={texto} cambiar={setTexto} texto="Buscar clubes" /></div>
      <Consulta de={clubes}>
        {(lista) => lista.length ? (
          <div className="rejilla">
            {lista.map((c) => (
              <article key={c.id} className="club">
                <Link to={`/clubes/${c.id}`}>
                  <Avatar de={c} tamano={64} />
                  <h2>{c.nombre}</h2>
                  <p className="resumen">{c.descripcion}</p>
                </Link>
                <footer><small>{cuantos(c.seguidores, 'seguidor', 'seguidores')}</small><BotonSeguir club={c} /></footer>
              </article>
            ))}
          </div>
        ) : <Vacio titulo="Ningún club coincide con tu búsqueda" />}
      </Consulta>
    </>
  );
}
