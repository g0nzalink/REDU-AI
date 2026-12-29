import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { useTitulo } from '../ui/basicos';
import { Marca, Pajaro } from '../ui/Logo';

const PALABRAS = ['Conectar.', 'Explorar.', 'Aprender.', 'Colaborar.', 'Crecer.'];

function useMaquina(palabras: string[]) {
  const quieto = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const [paso, setPaso] = useState({ palabra: 0, letras: quieto ? palabras[0]!.length : 0, borrando: false });
  const actual = palabras[paso.palabra]!;
  useEffect(() => {
    if (quieto) return;
    const completa = !paso.borrando && paso.letras === actual.length;
    const reloj = setTimeout(() => {
      if (completa) setPaso({ ...paso, borrando: true });
      else if (paso.borrando && paso.letras === 0) setPaso({ palabra: (paso.palabra + 1) % palabras.length, letras: 0, borrando: false });
      else setPaso({ ...paso, letras: paso.letras + (paso.borrando ? -1 : 1) });
    }, completa ? 1600 : paso.borrando ? 40 : 90);
    return () => clearTimeout(reloj);
  }, [paso, actual, palabras, quieto]);
  return actual.slice(0, paso.letras);
}

export function Portada() {
  useTitulo();
  const palabra = useMaquina(PALABRAS);
  return (
    <div className="portada-pagina">
      <header><Marca /><Link to="/entrar" className="boton texto">Entrar</Link></header>
      <main>
        <h1 aria-label="Tu lugar para conectar, explorar, aprender, colaborar y crecer.">
          <span aria-hidden="true">Tu lugar para<br /><em>{palabra}</em><i className="cursor" /></span>
        </h1>
        <p>Conecta con clubes, eventos y proyectos en tu universidad.</p>
        <div className="acciones">
          <Link to="/registro" className="boton principal grande">Crear cuenta</Link>
          <Link to="/entrar" className="boton suave grande">Ya tengo cuenta</Link>
        </div>
      </main>
      <div className="portada-arte" aria-hidden="true"><Pajaro interior="#1b171a" trazo="#fff" /></div>
      <footer>© {new Date().getFullYear()} RedU. Ningún derecho reservado.</footer>
    </div>
  );
}
