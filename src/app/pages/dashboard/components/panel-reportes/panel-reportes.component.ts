import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe } from '@angular/common';
import { BotonExportarComponent } from '../../../../utils/boton-exportar/boton-exportar.component';
import { FormatoReporte } from '../../../../models/reportes.model';
import { ReportesService } from '../../../../service/reportes.service';
import { CobroService } from '../../../../service/cobro.service';
import { CobroResumen } from '../../../../models/cobro.model';

/** Panel administrativo de descarga de reportes de ventas e inventario. */
@Component({
  selector: 'app-panel-reportes',
  imports: [CurrencyPipe, BotonExportarComponent],
  templateUrl: './panel-reportes.component.html',
})
export class PanelReportesComponent implements OnInit {
  private reportesService = inject(ReportesService);
  private cobroService = inject(CobroService);

  /** Meses en español para el selector de periodo. */
  readonly meses = [
    'Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio',
    'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre',
  ];
  /** Años disponibles en el selector: el actual y los cuatro anteriores. */
  readonly anios = Array.from({ length: 5 }, (_, indice) => new Date().getFullYear() - indice);
  mes = new Date().getMonth() + 1;
  anio = new Date().getFullYear();

  exportando: 'ventas' | 'inventario' | 'cobros' | null = null;
  mensajeError = '';
  mensajeExito = '';
  resumen?: CobroResumen;

  ngOnInit(): void {
    this.cobroService.obtenerResumenAdmin().subscribe({
      next: (resumen) => { this.resumen = resumen; },
      error: () => { this.resumen = undefined; }
    });
  }

  /** Descarga el reporte de ventas del mes seleccionado. */
  exportarVentas(formato: FormatoReporte): void {
    this.mensajeError = '';
    this.mensajeExito = '';
    this.exportando = 'ventas';
    this.reportesService.descargarVentas({ mes: this.mes, anio: this.anio }, formato).subscribe({
      next: () => {
        this.exportando = null;
        this.mensajeExito = 'Reporte de ventas descargado.';
      },
      error: (error: Error) => {
        this.exportando = null;
        this.mensajeError = error.message;
      },
    });
  }

  /** Descarga los cobros del mes seleccionado. */
  exportarCobros(formato: FormatoReporte): void {
    this.mensajeError = '';
    this.mensajeExito = '';
    this.exportando = 'cobros';
    this.reportesService.descargarCobros({ mes: this.mes, anio: this.anio }, formato).subscribe({
      next: () => {
        this.exportando = null;
        this.mensajeExito = 'Reporte de cobros descargado.';
      },
      error: (error: Error) => {
        this.exportando = null;
        this.mensajeError = error.message;
      },
    });
  }

  /** Descarga el inventario actual. */
  exportarInventario(formato: FormatoReporte): void {
    this.mensajeError = '';
    this.mensajeExito = '';
    this.exportando = 'inventario';
    this.reportesService.descargarInventario(formato).subscribe({
      next: () => {
        this.exportando = null;
        this.mensajeExito = 'Reporte de inventario descargado.';
      },
      error: (error: Error) => {
        this.exportando = null;
        this.mensajeError = error.message;
      },
    });
  }

  /** Actualiza el mes desde el selector sin enlace bidireccional. */
  cambiarMes(evento: Event): void {
    this.mes = Number((evento.target as HTMLSelectElement).value);
  }

  /** Actualiza el año desde el selector sin enlace bidireccional. */
  cambiarAnio(evento: Event): void {
    this.anio = Number((evento.target as HTMLSelectElement).value);
  }
}
