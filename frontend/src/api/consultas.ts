import { useInfiniteQuery, useMutation, useQuery, useQueryClient, type QueryClient } from '@tanstack/react-query';
import { api, consulta } from './cliente';
import type { Chat, Club, Pagina, Perfil, Publicacion } from './tipos';

export type FiltrosPublicacion = Partial<Record<'tipo' | 'q' | 'etiqueta' | 'autorId' | 'clubId' | 'estado' | 'cuando' | 'revision', string | number>>;

/** Lista paginada genérica: la clave de caché es la propia ruta. */
export function useListado<T>(clave: string, ruta: string, params: Record<string, string | number | boolean | undefined> = {}) {
  return useInfiniteQuery({
    queryKey: [clave, ruta, params],
    queryFn: ({ pageParam, signal }) => api.get<Pagina<T>>(ruta + consulta({ ...params, pagina: pageParam }), signal),
    initialPageParam: 0,
    getNextPageParam: (ultima) => (ultima.hayMas ? ultima.pagina + 1 : undefined),
    placeholderData: (anterior) => anterior,
  });
}

export const usePublicaciones = (filtros: FiltrosPublicacion) => useListado<Publicacion>('publicaciones', '/publicaciones', filtros);

export const usePublicacion = (id: number) =>
  useQuery({ queryKey: ['publicacion', id], queryFn: ({ signal }) => api.get<Publicacion>(`/publicaciones/${id}`, signal) });

export const useClubes = (q = '') =>
  useQuery({
    queryKey: ['clubes', q],
    queryFn: ({ signal }) => api.get<Club[]>('/clubes' + consulta({ q }), signal),
    placeholderData: (anterior) => anterior,
  });

export const useClub = (id: number) =>
  useQuery({ queryKey: ['club', id], queryFn: ({ signal }) => api.get<Club>(`/clubes/${id}`, signal) });

export const useClubesDe = (usuarioId: number) =>
  useQuery({ queryKey: ['clubes-de', usuarioId], queryFn: ({ signal }) => api.get<Club[]>(`/usuarios/${usuarioId}/clubes`, signal) });

export const usePerfil = (id: number) =>
  useQuery({ queryKey: ['perfil', id], queryFn: ({ signal }) => api.get<Perfil>(`/usuarios/${id}`, signal) });

export const useProximos = () =>
  useQuery({ queryKey: ['proximos'], queryFn: ({ signal }) => api.get<Publicacion[]>('/eventos/proximos', signal) });

export const useChats = () => useQuery({ queryKey: ['chats'], queryFn: ({ signal }) => api.get<Chat[]>('/chats', signal) });

export const useSinLeer = () =>
  useQuery({
    queryKey: ['notificaciones', 'sin-leer'],
    queryFn: async ({ signal }) => (await api.get<{ total: number }>('/notificaciones/sin-leer', signal)).total,
  });

const LISTAS = ['publicaciones', 'proximos', 'agenda', 'asistentes'];

/** Tras crear, editar o borrar, todo listado puede haber cambiado. */
export function refrescarPublicaciones(cache: QueryClient) {
  return Promise.all([...LISTAS, 'publicacion'].map((clave) => cache.invalidateQueries({ queryKey: [clave] })));
}

type Listas = { pages: Pagina<Publicacion>[] } | Publicacion[] | undefined;

/** Cambia una publicación en todos los listados donde aparezca, sin volver a pedirlos. */
export function reemplazar(cache: QueryClient, id: number, cambio: (p: Publicacion) => Publicacion) {
  const enLista = (lista: Publicacion[]) => lista.map((p) => (p.id === id ? cambio(p) : p));
  for (const clave of ['publicaciones', 'proximos', 'agenda']) {
    cache.setQueriesData<Listas>({ queryKey: [clave] }, (datos) => {
      if (!datos) return datos;
      if (Array.isArray(datos)) return enLista(datos);
      return { ...datos, pages: datos.pages.map((p) => ({ ...p, contenido: enLista(p.contenido) })) };
    });
  }
  cache.setQueryData<Publicacion>(['publicacion', id], (p) => p && cambio(p));
}

/** El corazón y la asistencia responden al instante y se corrigen si el servidor dice otra cosa. */
function useInterruptor(ruta: (id: number) => string, aplicar: (p: Publicacion) => Publicacion, estaActivo: (p: Publicacion) => boolean, despues: string[]) {
  const cache = useQueryClient();
  return useMutation({
    mutationFn: (p: Publicacion) => (estaActivo(p) ? api.borrar<Publicacion>(ruta(p.id)) : api.put<Publicacion>(ruta(p.id))),
    onMutate: (p) => reemplazar(cache, p.id, aplicar),
    onSuccess: (nueva) => {
      reemplazar(cache, nueva.id, () => nueva);
      despues.forEach((clave) => cache.invalidateQueries({ queryKey: [clave] }));
    },
    onError: (_error, p) => reemplazar(cache, p.id, () => p),
  });
}

export const useMeGusta = () =>
  useInterruptor(
    (id) => `/publicaciones/${id}/me-gusta`,
    (p) => ({ ...p, leDiMeGusta: !p.leDiMeGusta, meGusta: p.meGusta + (p.leDiMeGusta ? -1 : 1) }),
    (p) => p.leDiMeGusta,
    [],
  );

export const useAsistencia = () =>
  useInterruptor(
    (id) => `/eventos/${id}/asistentes/yo`,
    (p) => (p.evento ? { ...p, evento: { ...p.evento, asisto: !p.evento.asisto, asistentes: p.evento.asistentes + (p.evento.asisto ? -1 : 1) } } : p),
    (p) => p.evento?.asisto ?? false,
    ['agenda', 'asistentes'],
  );

export function useSeguir() {
  const cache = useQueryClient();
  return useMutation({
    mutationFn: (club: Club) => {
      const ruta = `/clubes/${club.id}/seguidores/yo`;
      return club.misRelaciones.includes('SEGUIDOR') ? api.borrar<Club>(ruta) : api.put<Club>(ruta);
    },
    onSuccess: (club) => {
      cache.setQueryData(['club', club.id], club);
      ['clubes', 'clubes-de', 'personas-club'].forEach((clave) => cache.invalidateQueries({ queryKey: [clave] }));
    },
  });
}
