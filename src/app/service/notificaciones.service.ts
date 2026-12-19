import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import {
  EstadoNotificacion,
  Notificacion,
  TipoNotificacion
} from '../models/notificacion.model';
import { Pagina } from '../models/pagina.model';

/** Consume la bitácora de correos y el reintento manual del panel administrador. */
@Injectable({
  providedIn: 'root',
})
export class NotificacionesService {
  private http = inject(HttpClient);
  private readonly url = `${API_URL}/api/admin/notificaciones`;

  /** Lista notificaciones con paginación y filtros opcionales. */
  listar(
    pagina: number,
    tamano: number,
    estado?: EstadoNotificacion | '',
    tipo?: TipoNotificacion | ''
  ): Observable<Pagina<Notificacion>> {
    let params = new HttpParams().set('page', pagina).set('size', tamano);
    if (estado) {
      params = params.set('estado', estado);
    }
    if (tipo) {
      params = params.set('tipo', tipo);
    }
    return this.http.get<Pagina<Notificacion>>(this.url, { params, responseType: 'json' });
  }

  /** Reintenta el envío de una notificación fallida. */
  reintentar(id: number): Observable<Notificacion> {
    return this.http.post<Notificacion>(`${this.url}/${id}/reintentar`, {}, { responseType: 'json' });
  }
}
