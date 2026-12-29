/** El pájaro de RedU. El interior toma el color del fondo donde se coloca. */
export function Pajaro({ className, interior = 'var(--fondo)', trazo = 'var(--rosa)' }: { className?: string; interior?: string; trazo?: string }) {
  return (
    <svg className={className} viewBox="14 27 400 379" aria-hidden="true">
      <path fill={trazo} d="M93 39H297L402 147V280A114 114 0 0 1 288 394H207A114 114 0 0 1 93 280V187H26V75H93Z" />
      <path fill={interior} d="M112 58H249V278H288V190H383V280A95 95 0 0 1 288 375H207A95 95 0 0 1 112 280V168H45V94H112ZM288 62L383 156H288Z" />
      <path className="ojo" fill="#fff" d="M145 99H201V151H145Z" />
    </svg>
  );
}

export function Marca() {
  return (
    <span className="marca">
      <Pajaro />
      <span>RedU</span>
    </span>
  );
}
