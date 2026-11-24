import { Component, EventEmitter, Input, OnInit, Output, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { Cuenta, Factura } from '../../../../models/facturacion.model';
import { FacturacionService } from '../../../../service/facturacion.service';
import { CobroService } from '../../../../service/cobro.service';

/** Cuenta en tiempo real y flujo de alta facturada de una mascota hospitalizada. */
@Component({
  selector: 'app-cuenta-mascota',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './cuenta-mascota.component.html'
})
export class CuentaMascotaComponent implements OnInit {
  @Input({ required: true }) mascotaId!: number;
  @Input() mascotaActiva = false;
  /** Avisa a la página contenedora que la mascota ya fue dada de alta. */
  @Output() altaEmitida = new EventEmitter<Factura>();

  private facturacionService = inject(FacturacionService);
  private cobroService = inject(CobroService);

  cuenta?: Cuenta;
  factura?: Factura;
  cargando = true;
  error = false;
  confirmando = false;
  procesando = false;
  reenviando = false;
  mensajeError = '';
  mensajeExito = '';

  /** Carga la cuenta al entrar a la ficha clínica. */
  ngOnInit(): void {
    this.cargarCuenta();
  }

  /** Muestra el resumen de confirmación antes de emitir la factura. */
  solicitarAlta(): void {
    this.confirmando = true;
    this.mensajeError = '';
  }

  /** Cierra el diálogo de confirmación sin emitir factura. */
  cancelarAlta(): void {
    this.confirmando = false;
    this.mensajeError = '';
  }

  /** Ejecuta el alta y muestra la factura resultante. */
  confirmarAlta(): void {
    if (!this.mascotaId || this.procesando) {
      return;
    }
    this.procesando = true;
    this.mensajeError = '';
    this.facturacionService.darDeAlta(this.mascotaId).subscribe({
      next: (factura) => {
        this.procesando = false;
        this.confirmando = false;
        this.factura = factura;
        this.altaEmitida.emit(factura);
      },
      error: () => {
        this.procesando = false;
        this.confirmando = false;
        this.mensajeError = 'No se pudo dar de alta y facturar la mascota.';
      }
    });
  }

  /** Descarga el PDF de una factura ya emitida. */
  descargarPdf(facturaId: number): void {
    this.facturacionService.descargarPdf(facturaId).subscribe({
      error: () => { this.mensajeError = 'No se pudo descargar el PDF de la factura.'; }
    });
  }

  /** Reenvía la cuenta de cobro al correo del dueño. */
  reenviarCuenta(): void {
    if (!this.factura || this.reenviando) {
      return;
    }
    this.reenviando = true;
    this.mensajeError = '';
    this.mensajeExito = '';
    this.cobroService.reenviarCuenta(this.factura.id).subscribe({
      next: ({ mensaje }) => {
        this.reenviando = false;
        this.mensajeExito = mensaje;
      },
      error: () => {
        this.reenviando = false;
        this.mensajeError = 'No se pudo reenviar la cuenta de cobro.';
      }
    });
  }

  /** Vuelve a pedir la cuenta al servidor. */
  private cargarCuenta(): void {
    this.cargando = true;
    this.error = false;
    this.facturacionService.obtenerCuenta(this.mascotaId).subscribe({
      next: (cuenta) => {
        this.cuenta = cuenta;
        this.cargando = false;
      },
      error: () => {
        this.error = true;
        this.cargando = false;
      }
    });
  }
}
