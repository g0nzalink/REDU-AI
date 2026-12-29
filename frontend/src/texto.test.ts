import { expect, test } from 'vitest';
import { leerEventos } from './api/sse';
import { CARRERAS, comoDia, ETIQUETAS, lunesDe, nombreDe, partirEnlaces, problemaDeCorreo } from './texto';

test('nombra las constantes con sus tildes', () => {
  expect(nombreDe('INGENIERIA_MECATRONICA')).toBe('Ingeniería mecatrónica');
  expect(nombreDe('HUMANIDADES_ARTES_Y_CIENCIAS_SOCIALES')).toBe('Humanidades, artes y ciencias sociales');
  expect(nombreDe('MESA_REDONDA')).toBe('Mesa redonda');
  const sinTilde = [...ETIQUETAS, ...CARRERAS].filter((c) => /CION$|SION$/.test(c) && !/ó/.test(nombreDe(c)));
  expect(sinTilde).toEqual([]);
});

test('los enlaces no se comen el punto final ni aceptan otros esquemas', () => {
  expect(partirEnlaces('Mira https://icpc.global/reglas. javascript:alert(1)')).toEqual([
    { texto: 'Mira ' }, { texto: 'icpc.global/reglas', enlace: 'https://icpc.global/reglas' }, { texto: '. javascript:alert(1)' },
  ]);
});

test('la semana empieza el lunes, también en domingo y en cambio de año', () => {
  expect(comoDia(lunesDe(new Date(2027, 0, 3, 23, 59)))).toBe('2026-12-28');
  expect(comoDia(lunesDe(new Date(2026, 11, 28)))).toBe('2026-12-28');
});

test('lee eventos SSE partidos en varios trozos', () => {
  const primero = leerEventos(':conectado\n\nevent:mensaje\ndata: {"a":1}\n\nevent:noti');
  expect(primero.eventos).toEqual([{ nombre: 'mensaje', datos: '{"a":1}' }]);
  expect(leerEventos(primero.resto + 'ficacion\ndata: x\n\n').eventos).toEqual([{ nombre: 'notificacion', datos: 'x' }]);
});

test('distingue correos de alumno y de profesor', () => {
  expect(problemaDeCorreo('ana.torres@utec.edu.pe', 'alumno')).toBeNull();
  expect(problemaDeCorreo('atorres@utec.edu.pe', 'alumno')).toMatch(/punto/);
  expect(problemaDeCorreo('ana.torres@utec.edu.pe', 'profesor')).toMatch(/alumno/);
});
