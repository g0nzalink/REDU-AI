import { useQuery, useQueryClient } from '@tanstack/react-query';
import { createContext, use, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { alCaducarSesion, api, guardarToken, hayToken } from './cliente';
import type { Perfil, Sesion } from './tipos';

interface Contexto {
  conectado: boolean;
  entrar: (sesion: Sesion) => void;
  salir: () => void;
}

const ContextoSesion = createContext<Contexto | null>(null);

export function ProveedorSesion({ children }: { children: ReactNode }) {
  const cache = useQueryClient();
  const [conectado, setConectado] = useState(hayToken);

  const salir = useCallback(() => {
    guardarToken(null);
    setConectado(false);
    cache.clear();
  }, [cache]);

  const entrar = useCallback((sesion: Sesion) => {
    cache.clear();
    guardarToken(sesion.token);
    cache.setQueryData(['yo'], sesion.usuario);
    setConectado(true);
  }, [cache]);

  useEffect(() => alCaducarSesion(salir), [salir]);

  return <ContextoSesion value={useMemo(() => ({ conectado, entrar, salir }), [conectado, entrar, salir])}>{children}</ContextoSesion>;
}

export function useSesion() {
  const contexto = use(ContextoSesion);
  if (!contexto) throw new Error('Falta ProveedorSesion');
  return contexto;
}

export function useMiPerfil() {
  return useQuery({ queryKey: ['yo'], queryFn: ({ signal }) => api.get<Perfil>('/yo', signal), staleTime: 5 * 60_000 });
}

/** Solo dentro de las páginas privadas: el marco espera a que el perfil esté cargado. */
export function useYo(): Perfil {
  const { data } = useMiPerfil();
  if (!data) throw new Error('El perfil todavía no cargó');
  return data;
}
