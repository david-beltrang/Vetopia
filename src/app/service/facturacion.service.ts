import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, tap, map } from 'rxjs';
import { API_URL } from '../config/api.config';
import { Cuenta, Factura, FacturaResumen, Tarifa } from '../models/facturacion.model';
import { descargarArchivo } from '../utils/descargar-archivo';
import { extraerNombreArchivo } from '../utils/nombre-archivo';

/** Consume los endpoints de cuenta, alta, facturas, PDF y tarifa diaria. */
@Injectable({
  providedIn: 'root',
})
export class FacturacionService {
  private http = inject(HttpClient);
  private readonly url = `${API_URL}/api`;

  /** Calcula la cuenta parcial de una hospitalización sin persistir. */
  obtenerCuenta(mascotaId: number): Observable<Cuenta> {
    return this.http.get<Cuenta>(`${this.url}/mascotas/${mascotaId}/cuenta`, { responseType: 'json' });
  }

  /** Da de alta la mascota y devuelve la factura emitida. */
  darDeAlta(mascotaId: number): Observable<Factura> {
    return this.http.post<Factura>(`${this.url}/mascotas/${mascotaId}/alta`, {}, { responseType: 'json' });
  }

  /** Lista las facturas de una mascota. */
  listarFacturas(mascotaId: number): Observable<FacturaResumen[]> {
    return this.http.get<FacturaResumen[]>(`${this.url}/mascotas/${mascotaId}/facturas`, { responseType: 'json' });
  }

  /** Obtiene el detalle de una factura. */
  obtenerFactura(facturaId: number): Observable<Factura> {
    return this.http.get<Factura>(`${this.url}/facturas/${facturaId}`, { responseType: 'json' });
  }

  /** Descarga el PDF de una factura usando la utilidad compartida. */
  descargarPdf(facturaId: number): Observable<Blob> {
    return this.http
      .get(`${this.url}/facturas/${facturaId}/pdf`, {
        responseType: 'blob',
        observe: 'response',
      })
      .pipe(
        tap((respuesta) => descargarArchivo(
          respuesta.body as Blob,
          extraerNombreArchivo(respuesta.headers.get('Content-Disposition'), `factura-${facturaId}.pdf`)
        )),
        map((respuesta) => respuesta.body as Blob),
      );
  }

  /** Consulta la tarifa diaria vigente. */
  obtenerTarifa(): Observable<Tarifa> {
    return this.http.get<Tarifa>(`${this.url}/admin/configuracion/tarifa`, { responseType: 'json' });
  }

  /** URL pública incluida en los correos de cuenta de cobro. */
  obtenerUrlFrontend(): Observable<{ url: string }> {
    return this.http.get<{ url: string }>(`${this.url}/admin/configuracion/frontend-url`);
  }

  /** Actualiza la tarifa diaria de la clínica. */
  actualizarTarifa(tarifaDiaria: number): Observable<Tarifa> {
    return this.http.put<Tarifa>(`${this.url}/admin/configuracion/tarifa`, { tarifaDiaria }, { responseType: 'json' });
  }
}
