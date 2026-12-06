export function currency(valor: number | null | undefined): string {
  if (valor === null || valor === undefined || Number.isNaN(valor)) {
    return 'S/ 0.00';
  }
  const [entero, decimales] = valor.toFixed(2).split('.');
  const agrupado = entero.replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  return `S/ ${agrupado}.${decimales}`;
}

export function date(valor: string | null | undefined): string {
  if (!valor) {
    return '—';
  }
  const soloFecha = valor.slice(0, 10);
  const [anio, mes, dia] = soloFecha.split('-');
  if (!anio || !mes || !dia) {
    return '—';
  }
  return `${dia}/${mes}/${anio}`;
}

export function dateTime(valor: string | null | undefined): string {
  if (!valor) {
    return '—';
  }
  const fecha = date(valor);
  const hora = valor.slice(11, 16);
  return hora ? `${fecha} ${hora}` : fecha;
}

export function km(valor: number | null | undefined): string {
  if (valor === null || valor === undefined || Number.isNaN(valor)) {
    return '0 km';
  }
  const agrupado = String(valor).replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
  return `${agrupado} km`;
}
