import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import {
  EstadoNotificacion,
  Notificacion,
  TipoNotificacion
} from '../../models/notificacion.model';
import { Pagina } from '../../models/pagina.model';
import { NotificacionesService } from '../../service/notificaciones.service';
import { FooterPortalComponent } from '../../utils/footer-portal/footer-portal.component';
import { HeaderAdminComponent } from '../../utils/header-admin/header-admin.component';

/** Pantalla administrativa para consultar la bitácora de correos y reintentar fallos. */
@Component({
  selector: 'app-notificaciones-admin',
  imports: [ReactiveFormsModule, DatePipe, HeaderAdminComponent, FooterPortalComponent],
  templateUrl: './notificaciones-admin.component.html'
})
export class NotificacionesAdminComponent implements OnInit {
  private notificacionesService = inject(NotificacionesService);

  /** Debe coincidir con app.mail.max-intentos del backend. */
  private readonly maxIntentos = 3;
  private readonly tamanoPagina = 20;

  adminId = Number(localStorage.getItem('userId')) || 0;
  estados: EstadoNotificacion[] = ['PENDIENTE', 'ENVIADO', 'FALLIDO', 'OMITIDO'];
  tipos: TipoNotificacion[] = [
    'MASCOTA_REGISTRADA',
    'TRATAMIENTO_APLICADO',
    'MASCOTA_ALTA'
  ];

  filtros = new FormGroup({
    estado: new FormControl<EstadoNotificacion | ''>(''),
    tipo: new FormControl<TipoNotificacion | ''>('')
  });

  pagina: Pagina<Notificacion> | null = null;
  paginaActual = 0;
  cargando = true;
  reintentandoId: number | null = null;
  mensaje: string | null = null;
  esError = false;

  ngOnInit(): void {
    this.cargar();
  }

  /** Aplica los filtros desde la primera página. */
  aplicarFiltros(): void {
    this.paginaActual = 0;
    this.cargar();
  }

  /** Carga una página usando los filtros vigentes. */
  cargar(): void {
    this.cargando = true;
    this.mensaje = null;
    const { estado, tipo } = this.filtros.getRawValue();
    this.notificacionesService
      .listar(this.paginaActual, this.tamanoPagina, estado ?? '', tipo ?? '')
      .pipe(finalize(() => (this.cargando = false)))
      .subscribe({
        next: (respuesta) => (this.pagina = respuesta),
        error: () => this.mostrarError('No se pudo cargar la bitácora de correos.')
      });
  }

  /** Va a la página indicada si está dentro del rango disponible. */
  irAPagina(pagina: number): void {
    if (pagina < 0 || (this.pagina && pagina >= this.pagina.totalPaginas)) {
      return;
    }
    this.paginaActual = pagina;
    this.cargar();
  }

  /** Reintenta una notificación fallida que todavía tenga intentos disponibles. */
  reintentar(notificacion: Notificacion): void {
    if (!this.puedeReintentar(notificacion) || this.reintentandoId !== null) {
      return;
    }
    this.reintentandoId = notificacion.id;
    this.mensaje = null;
    this.notificacionesService
      .reintentar(notificacion.id)
      .pipe(finalize(() => (this.reintentandoId = null)))
      .subscribe({
        next: (actualizada) => {
          this.cargar();
          this.esError = actualizada.estado !== 'ENVIADO';
          this.mensaje = this.esError
            ? 'El reintento siguió fallando; revisa el mensaje de error.'
            : 'Correo reenviado correctamente.';
        },
        error: () => this.mostrarError('No se pudo reintentar el envío.')
      });
  }

  /** Solo se puede reintentar un fallo con intentos restantes. */
  puedeReintentar(notificacion: Notificacion): boolean {
    return notificacion.estado === 'FALLIDO' && notificacion.intentos < this.maxIntentos;
  }

  /** Etiqueta legible del tipo de notificación. */
  etiquetaTipo(tipo: TipoNotificacion): string {
    return {
      MASCOTA_REGISTRADA: 'Mascota registrada',
      TRATAMIENTO_APLICADO: 'Tratamiento aplicado',
      MASCOTA_ALTA: 'Alta y factura'
    }[tipo];
  }

  /** Clases de la insignia según el estado del envío. */
  claseEstado(estado: EstadoNotificacion): string {
    const base = 'inline-flex rounded-full px-3 py-1 text-xs font-semibold';
    return {
      ENVIADO: `${base} bg-green-100 text-green-800`,
      FALLIDO: `${base} bg-red-100 text-red-800`,
      OMITIDO: `${base} bg-gray-200 text-gray-700`,
      PENDIENTE: `${base} bg-yellow-100 text-yellow-800`
    }[estado];
  }

  /** Muestra un mensaje de error y limpia el estado de carga. */
  private mostrarError(texto: string): void {
    this.esError = true;
    this.mensaje = texto;
  }
}
