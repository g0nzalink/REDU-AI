import { useState } from 'react';
import { useListado } from '../api/consultas';
import type { Perfil } from '../api/tipos';
import { nombreDe } from '../texto';
import { Encabezado, useDemorado, useTitulo, Vacio } from '../ui/basicos';
import { Buscador, FilaPersona, ListaInfinita } from '../ui/listas';

export const areaDe = (p: Perfil) =>
  p.rol === 'ADMINISTRADOR' ? 'Administración' : p.rol === 'PROFESOR' ? `Docente, ${nombreDe(p.departamento ?? '')}` : nombreDe(p.carrera ?? '');

export function Personas() {
  useTitulo('Personas');
  const [texto, setTexto] = useState('');
  const personas = useListado<Perfil>('personas', '/usuarios', { q: useDemorado(texto.trim()) });
  return (
    <>
      <Encabezado titulo="Personas" />
      <div className="filtros"><Buscador valor={texto} cambiar={setTexto} texto="Buscar por nombre, correo o descripción" /></div>
      <ListaInfinita lista={personas} className="lista" vacio={<Vacio titulo="No encontramos a nadie con ese nombre" />}>
        {(p) => <FilaPersona key={p.id} persona={p} detalle={areaDe(p)} />}
      </ListaInfinita>
    </>
  );
}
