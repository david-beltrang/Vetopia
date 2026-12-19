import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, catchError, from, map, switchMap, tap, throwError } from 'rxjs';
import { API_URL } from '../config/api.config';
import { FormatoReporte, PeriodoReporte } from '../models/reportes.model';
import { descargarArchivo } from '../utils/descargar-archivo';
import { extraerNombreArchivo } from '../utils/nombre-archivo';

/** Consume los endpoints de exportación y guarda el archivo con el nombre del servidor. */
@Injectable({
  providedIn: 'root',
})
export class ReportesService {
  private http = inject(HttpClient);
  private readonly url = `${API_URL}/api/reportes`;

  /** Descarga el historial médico de una mascota propia o a cargo. */
  descargarHistorial(mascotaId: number, formato: FormatoReporte): Observable<void> {
    return this.descargar(
      `/mascotas/${mascotaId}/historial`,
      { formato },
      `historial-mascota-${mascotaId}.${formato}`
    );
  }

  /** Descarga las ventas del mes indicado; omite parámetros para usar el mes actual. */
  descargarVentas(periodo?: PeriodoReporte, formato: FormatoReporte = 'pdf'): Observable<void> {
    const parametros: Record<string, string | number> = { formato };
    if (periodo) {
      parametros['mes'] = periodo.mes;
      parametros['anio'] = periodo.anio;
    }
    return this.descargar('/ventas', parametros, `ventas.${formato}`);
  }

  /** Descarga los cobros del mes indicado. */
  descargarCobros(periodo?: PeriodoReporte, formato: FormatoReporte = 'pdf'): Observable<void> {
    const parametros: Record<string, string | number> = { formato };
    if (periodo) {
      parametros['mes'] = periodo.mes;
      parametros['anio'] = periodo.anio;
    }
    return this.descargar('/cobros', parametros, `cobros.${formato}`);
  }

  /** Descarga el inventario actual ordenado por nivel de alerta. */
  descargarInventario(formato: FormatoReporte = 'pdf'): Observable<void> {
    return this.descargar('/inventario', { formato }, `inventario.${formato}`);
  }

  /** Petición común: lee la respuesta como Blob y propaga errores con mensaje legible. */
  private descargar(
    ruta: string,
    parametros: Record<string, string | number>,
    nombrePorDefecto: string
  ): Observable<void> {
    let params = new HttpParams();
    Object.entries(parametros).forEach(([clave, valor]) => {
      params = params.set(clave, String(valor));
    });
    return this.http
      .get(`${this.url}${ruta}`, { params, responseType: 'blob', observe: 'response' })
      .pipe(
        tap((respuesta) => {
          const nombre = extraerNombreArchivo(
            respuesta.headers.get('Content-Disposition'),
            nombrePorDefecto
          );
          descargarArchivo(respuesta.body ?? new Blob(), nombre);
        }),
        map(() => undefined),
        catchError((error: HttpErrorResponse) => this.convertirError(error))
      );
  }

  /** Los errores del servidor llegan como Blob; se convierten antes de mostrarlos. */
  private convertirError(error: HttpErrorResponse): Observable<never> {
    const cuerpo = error.error;
    if (cuerpo instanceof Blob) {
      return from(cuerpo.text()).pipe(
        map((texto) => {
          try {
            const parseado = JSON.parse(texto) as { message?: string };
            return parseado.message ?? 'No se pudo descargar el reporte.';
          } catch {
            return 'No se pudo descargar el reporte.';
          }
        }),
        switchMap((mensaje) => throwError(() => new Error(mensaje)))
      );
    }
    const mensaje =
      (error.error as { message?: string } | null)?.message ?? 'No se pudo descargar el reporte.';
    return throwError(() => new Error(mensaje));
  }
}
