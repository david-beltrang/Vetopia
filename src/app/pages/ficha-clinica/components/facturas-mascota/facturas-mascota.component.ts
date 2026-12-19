import { Component, Input, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { FacturaResumen } from '../../../../models/facturacion.model';
import { FacturacionService } from '../../../../service/facturacion.service';

/** Lista reutilizable de facturas de una mascota con descarga de PDF. */
@Component({
  selector: 'app-facturas-mascota',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './facturas-mascota.component.html'
})
export class FacturasMascotaComponent implements OnInit {
  @Input({ required: true }) mascotaId!: number;

  private facturacionService = inject(FacturacionService);

  facturas: FacturaResumen[] = [];
  cargando = true;
  error = false;
  mensajeError = '';

  /** Carga el historial de facturas al entrar en la vista. */
  ngOnInit(): void {
    this.cargarFacturas();
  }

  /** Recarga la lista, por ejemplo después de emitir una factura nueva. */
  cargarFacturas(): void {
    this.cargando = true;
    this.error = false;
    this.facturacionService.listarFacturas(this.mascotaId).subscribe({
      next: (facturas) => {
        this.facturas = facturas;
        this.cargando = false;
      },
      error: () => {
        this.error = true;
        this.cargando = false;
      }
    });
  }

  /** Descarga el PDF de la factura seleccionada. */
  descargarPdf(facturaId: number): void {
    this.mensajeError = '';
    this.facturacionService.descargarPdf(facturaId).subscribe({
      error: () => { this.mensajeError = 'No se pudo descargar el PDF de la factura.'; }
    });
  }
}
