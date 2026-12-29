import type { Publicacion } from '../api/tipos';
import { diaCorto, fecha, hora, mesCorto } from '../texto';

// Las piezas salen de la geometría del logo: bloque, esquina cortada, base redonda y ojo cuadrado.
const PIEZAS = [
  'M0 0H100V100H0Z',
  'M0 0H100L0 100Z',
  'M0 0H100V50A50 50 0 0 1 50 100A50 50 0 0 1 0 50Z',
  'M0 0A100 100 0 0 1 100 100H0Z',
  'M25 25H75V75H25Z',
  'M0 0H60L100 40V100H0Z',
];
const ROSA = '#F40050';
const AMARILLO = '#FFC800';
const NEGRO = '#1b171a';
const BLANCO = '#fff';
/** Cada combinación: fondo, texto y colores de las piezas. */
const COMBINACIONES = [
  { fondo: ROSA, texto: BLANCO, piezas: [NEGRO, AMARILLO, BLANCO] },
  { fondo: AMARILLO, texto: NEGRO, piezas: [NEGRO, ROSA, BLANCO] },
  { fondo: '#f4eff2', texto: NEGRO, piezas: [ROSA, NEGRO, AMARILLO] },
  { fondo: '#3a1024', texto: BLANCO, piezas: [ROSA, AMARILLO, BLANCO] },
] as const;

/** Generador con semilla: el mismo evento siempre tiene el mismo afiche. */
function azar(semilla: number) {
  let n = semilla * 2654435761;
  return (hasta: number) => {
    n = Math.imul(n ^ (n >>> 15), 2246822519) + 0x9e3779b9;
    return ((n ^ (n >>> 13)) >>> 0) % hasta;
  };
}

function Composicion({ id, colores }: { id: number; colores: readonly string[] }) {
  const siguiente = azar(id);
  return (
    <svg className="afiche-piezas" viewBox="0 0 400 300" preserveAspectRatio="xMaxYMid slice" aria-hidden="true">
      {Array.from({ length: 12 }, (_, i) => {
        const [x, y] = [(i % 4) * 100, Math.floor(i / 4) * 100];
        const pieza = PIEZAS[siguiente(PIEZAS.length)];
        const color = colores[siguiente(colores.length)];
        const giro = siguiente(4) * 90;
        // La primera columna queda más vacía para que la fecha respire.
        if (i % 4 === 0 && siguiente(3) > 0) return null;
        return <path key={i} d={pieza} fill={color} transform={`translate(${x} ${y}) rotate(${giro} 50 50)`} />;
      })}
    </svg>
  );
}

export function Afiche({ publicacion: p }: { publicacion: Publicacion }) {
  if (!p.evento) return p.imagenUrl ? <img className="portada" src={p.imagenUrl} alt="" loading="lazy" /> : null;
  const cuando = fecha(p.evento.fecha);
  const combinacion = COMBINACIONES[p.id % COMBINACIONES.length]!;
  return (
    <div className={p.imagenUrl ? 'afiche con-foto' : 'afiche'} style={{ background: combinacion.fondo, color: combinacion.texto }}>
      {p.imagenUrl ? <img src={p.imagenUrl} alt="" loading="lazy" /> : <Composicion id={p.id} colores={combinacion.piezas} />}
      <time className="afiche-fecha" dateTime={p.evento.fecha} aria-label={`${diaCorto(cuando)}, ${hora(cuando)}`}>
        <b>{cuando.getDate()}</b>
        <span>{mesCorto(cuando)}</span>
      </time>
    </div>
  );
}
