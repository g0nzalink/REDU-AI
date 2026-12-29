import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api, ErrorApi, mensajeDe, soloImagen } from '../api/cliente';
import { useYo } from '../api/sesion';
import type { Perfil } from '../api/tipos';
import { Avatar, Boton, Campo, Encabezado, useAviso, useTitulo } from '../ui/basicos';
import { BotonImagen } from '../ui/imagen';
import { Pestanas } from '../ui/listas';
import { areaDe } from './Personas';

export function Ajustes() {
  useTitulo('Configuración');
  const yo = useYo();
  const cache = useQueryClient();
  const avisar = useAviso();
  const [username, setUsername] = useState(yo.username);
  const [descripcion, setDescripcion] = useState(yo.descripcion ?? '');
  const [tema, setTema] = useState(document.documentElement.dataset.tema ?? 'oscuro');
  const alGuardar = (mensaje: string) => (perfil: Perfil) => {
    cache.setQueryData(['yo'], perfil);
    ['perfil', 'personas', 'publicaciones', 'publicacion', 'comentarios'].forEach((clave) => cache.invalidateQueries({ queryKey: [clave] }));
    avisar(mensaje);
  };
  const fallar = (e: unknown) => avisar(mensajeDe(e), true);
  const guardar = useMutation({ mutationFn: () => api.patch<Perfil>('/yo', { username, descripcion }), onSuccess: alGuardar('Perfil actualizado'), onError: fallar });
  const foto = useMutation({ mutationFn: (i: File) => api.put<Perfil>('/yo/foto', soloImagen(i)), onSuccess: alGuardar('Foto actualizada'), onError: fallar });
  const campos = guardar.error instanceof ErrorApi ? guardar.error.campos : {};
  const sinCambios = username.trim() === yo.username && descripcion.trim() === (yo.descripcion ?? '');
  const cambiarTema = (nuevo: string) => {
    document.documentElement.dataset.tema = nuevo;
    localStorage.setItem('redu.tema', nuevo);
    setTema(nuevo);
  };
  return (
    <>
      <Encabezado titulo="Configuración" />
      <section className="perfil">
        <Avatar de={yo} tamano={104} />
        <div>
          <p><b>{yo.email}</b></p>
          <p className="nota">{areaDe(yo)}</p>
          <div className="acciones"><BotonImagen cargando={foto.isPending} alElegir={(i) => foto.mutate(i)}>Cambiar foto</BotonImagen></div>
        </div>
      </section>
      <form className="formulario" onSubmit={(e) => { e.preventDefault(); guardar.mutate(); }}>
        <Campo etiqueta="Nombre de usuario" error={campos.username}><input required minLength={3} maxLength={40} value={username} onChange={(e) => setUsername(e.target.value)} /></Campo>
        <Campo etiqueta="Descripción" error={campos.descripcion} ayuda={`${descripcion.length} de 500`}><textarea rows={4} maxLength={500} value={descripcion} onChange={(e) => setDescripcion(e.target.value)} /></Campo>
        <div className="acciones"><Boton type="submit" variante="principal" cargando={guardar.isPending} disabled={sinCambios}>Guardar cambios</Boton></div>
      </form>
      <h2 className="seccion">Apariencia</h2>
      <Pestanas etiqueta="Tema" activa={tema} opciones={[['oscuro', 'Oscuro'], ['claro', 'Claro']]} cambiar={cambiarTema} />
    </>
  );
}
