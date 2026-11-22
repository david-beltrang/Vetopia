import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../config/api.config';
import { ActualizarUmbral, AlertaInventario } from '../models/alerta-inventario.model';

/** Consume los endpoints de alertas de inventario y de umbrales mínimos. */
@Injectable({
  providedIn: 'root',
})
export class InventarioService {
  private http = inject(HttpClient);
  private readonly url = `${API_URL}/admin/inventario`;

  /** Obtiene los medicamentos que están por debajo de su umbral mínimo. */
  obtenerAlertas(): Observable<AlertaInventario[]> {
    return this.http.get<AlertaInventario[]>(`${this.url}/alertas`);
  }

  /** Actualiza el umbral mínimo de un medicamento. La respuesta es 204 sin cuerpo. */
  actualizarUmbral(medicamentoId: number, umbralMinimo: number): Observable<void> {
    const cuerpo: ActualizarUmbral = { umbralMinimo };
    return this.http.put<void>(
      `${API_URL}/admin/medicamentos/${medicamentoId}/umbral`,
      cuerpo
    );
  }
}
