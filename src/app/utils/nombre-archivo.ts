/**
 * Extrae el nombre sugerido por el servidor de una cabecera Content-Disposition.
 * Las rutas relativas se descartan para que el navegador nunca escriba fuera de Descargas.
 */
export function extraerNombreArchivo(
  cabecera: string | null | undefined,
  nombrePorDefecto: string
): string {
  if (!cabecera) {
    return nombrePorDefecto;
  }
  const codificado = /filename\*\s*=\s*UTF-8''([^;]+)/i.exec(cabecera);
  if (codificado?.[1]) {
    return limpiar(decodeURIComponent(codificado[1]), nombrePorDefecto);
  }
  const simple = /filename\s*=\s*"([^"]+)"|filename\s*=\s*([^;]+)/i.exec(cabecera);
  return limpiar((simple?.[1] ?? simple?.[2] ?? '').trim(), nombrePorDefecto);
}

/** Quita comillas, barras y segmentos de directorio del nombre propuesto. */
function limpiar(nombre: string, nombrePorDefecto: string): string {
  const seguro = nombre
    .replace(/^["']|["']$/g, '')
    .replace(/\\/g, '/')
    .split('/')
    .pop()
    ?.replace(/\.\./g, '')
    .trim();
  return seguro ? seguro : nombrePorDefecto;
}
