import '@fontsource-variable/archivo/wdth.css';
import './estilos.css';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { ErrorApi } from './api/cliente';
import { ProveedorSesion } from './api/sesion';
import { App } from './App';
import { ProveedorAvisos } from './ui/basicos';

const cache = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      // Reintentar un 404 o un 403 no cambia la respuesta.
      retry: (intentos, error) => intentos < 2 && !(error instanceof ErrorApi && error.estado >= 400 && error.estado < 500),
    },
  },
});

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <QueryClientProvider client={cache}>
      <BrowserRouter>
        <ProveedorAvisos>
          <ProveedorSesion>
            <App />
          </ProveedorSesion>
        </ProveedorAvisos>
      </BrowserRouter>
    </QueryClientProvider>
  </StrictMode>,
);
