import { ImagePlus } from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';
import { Boton } from './basicos';

const LADO_MAXIMO = 1600;

/** Las fotos de celular pesan varios MB: se achican antes de subirlas, respetando su orientación. */
export async function achicar(original: File): Promise<File> {
  try {
    const mapa = await createImageBitmap(original);
    const escala = Math.min(1, LADO_MAXIMO / Math.max(mapa.width, mapa.height));
    if (escala === 1 && original.size < 600_000) return original;
    const lienzo = document.createElement('canvas');
    lienzo.width = Math.round(mapa.width * escala);
    lienzo.height = Math.round(mapa.height * escala);
    lienzo.getContext('2d')!.drawImage(mapa, 0, 0, lienzo.width, lienzo.height);
    const tipo = original.type === 'image/png' ? 'image/webp' : 'image/jpeg';
    const datos = await new Promise<Blob | null>((listo) => lienzo.toBlob(listo, tipo, 0.85));
    return datos && datos.size < original.size ? new File([datos], original.name, { type: datos.type }) : original;
  } catch {
    // Si el navegador no puede abrirla, el servidor explica por qué la rechaza.
    return original;
  }
}

export function useVistaPrevia(archivo: File | null) {
  const url = useMemo(() => (archivo ? URL.createObjectURL(archivo) : null), [archivo]);
  useEffect(() => () => { if (url) URL.revokeObjectURL(url); }, [url]);
  return url;
}

export function BotonImagen({ alElegir, children, cargando }: { alElegir: (imagen: File) => void; children: string; cargando?: boolean }) {
  const entrada = useRef<HTMLInputElement>(null);
  const [achicando, setAchicando] = useState(false);
  return (
    <>
      <input ref={entrada} type="file" accept="image/png,image/jpeg,image/webp" hidden
        onChange={async (e) => {
          const archivo = e.target.files?.[0];
          e.target.value = '';
          if (!archivo) return;
          setAchicando(true);
          alElegir(await achicar(archivo));
          setAchicando(false);
        }} />
      <Boton cargando={cargando || achicando} onClick={() => entrada.current?.click()}><ImagePlus aria-hidden="true" />{children}</Boton>
    </>
  );
}
