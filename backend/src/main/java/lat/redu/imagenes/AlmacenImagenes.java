package lat.redu.imagenes;

/** Puerto de almacenamiento: guarda una imagen ya validada y devuelve la URL con la que se muestra. */
public interface AlmacenImagenes {
    String guardar(Imagen imagen);

    /** Borra una imagen propia. Ignora las URLs que no pertenecen a este almacén. */
    void eliminar(String url);
}
