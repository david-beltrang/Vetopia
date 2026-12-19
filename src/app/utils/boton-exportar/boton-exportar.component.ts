import { Component, input, output } from '@angular/core';
import { FormatoReporte } from '../../models/reportes.model';

/** Par de botones para elegir PDF o Excel al exportar un reporte. */
@Component({
  selector: 'app-boton-exportar',
  template: `
    <div class="inline-flex flex-wrap items-center gap-2" role="group" aria-label="Formato de exportación">
      <span class="font-label-md text-label-md text-on-surface-variant">{{ etiqueta() }}:</span>
      <button
        type="button"
        class="inline-flex items-center gap-1 rounded-full border border-primary px-4 py-2 font-button text-xs uppercase text-primary hover:bg-primary/10 disabled:cursor-not-allowed disabled:opacity-50"
        [disabled]="deshabilitado()"
        (click)="exportar.emit('pdf')">
        <span class="material-symbols-outlined text-base">picture_as_pdf</span>
        PDF
      </button>
      <button
        type="button"
        class="inline-flex items-center gap-1 rounded-full border border-primary px-4 py-2 font-button text-xs uppercase text-primary hover:bg-primary/10 disabled:cursor-not-allowed disabled:opacity-50"
        [disabled]="deshabilitado()"
        (click)="exportar.emit('xlsx')">
        <span class="material-symbols-outlined text-base">table_chart</span>
        Excel
      </button>
    </div>
  `,
})
export class BotonExportarComponent {
  /** Etiqueta que describe qué se está exportando. */
  readonly etiqueta = input('Exportar');
  /** Desactiva ambos botones mientras se genera el archivo. */
  readonly deshabilitado = input(false);
  /** Formato elegido por el usuario. */
  readonly exportar = output<FormatoReporte>();
}
