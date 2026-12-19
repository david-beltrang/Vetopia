import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable, tap, map } from 'rxjs';
import { API_URL } from '../config/api.config';
import { CobroResumen, ComprobantePago, CuentaCobro } from '../models/cobro.model';
import { AuthService } from './auth.service';
import { descargarArchivo } from '../utils/descargar-archivo';
import { extraerNombreArchivo } from '../utils/nombre-archivo';

/** Consume cuentas de cobro, pago simulado y reenvío de correos. */
@Injectable({
  providedIn: 'root',
})
export class CobroService {
  private http = inject(HttpClient);
  private auth = inject(AuthService);
  private readonly url = `${API_URL}/api`;

  listarDelCliente(): Observable<CuentaCobro[]> {
    return this.http.get<CuentaCobro[]>(`${this.url}/cliente/cuentas`);
  }

  obtenerDelCliente(facturaId: number): Observable<CuentaCobro> {
    return this.http.get<CuentaCobro>(`${this.url}/cliente/cuentas/${facturaId}`);
  }

  pagarSimulado(facturaId: number): Observable<ComprobantePago> {
    return this.http.post<ComprobantePago>(`${this.url}/cliente/cuentas/${facturaId}/pagar`, {});
  }

  descargarComprobante(facturaId: number): Observable<Blob> {
    return this.http
      .get(`${this.url}/cliente/cuentas/${facturaId}/comprobante`, {
        responseType: 'blob',
        observe: 'response',
      })
      .pipe(
        tap((respuesta) => descargarArchivo(
          respuesta.body as Blob,
          extraerNombreArchivo(respuesta.headers.get('Content-Disposition'), `comprobante-${facturaId}.pdf`)
        )),
        map((respuesta) => respuesta.body as Blob),
      );
  }

  /** Elige el endpoint según el rol autenticado: veterinario o administrador. */
  reenviarCuenta(facturaId: number): Observable<{ mensaje: string }> {
    const rol = this.auth.getRol();
    const prefijo = rol === 'ADMINISTRADOR' ? 'admin' : 'veterinario';
    return this.http.post<{ mensaje: string }>(
      `${this.url}/${prefijo}/facturas/${facturaId}/reenviar-cuenta`,
      {}
    );
  }

  obtenerResumenAdmin(): Observable<CobroResumen> {
    return this.http.get<CobroResumen>(`${this.url}/admin/cobros/resumen`);
  }
}
