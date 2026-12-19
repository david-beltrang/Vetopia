import { Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { AlertaInventario } from '../../../../models/alerta-inventario.model';
import { InventarioService } from '../../../../service/inventario.service';

/** Tarjeta del dashboard administrativo con las alertas de inventario bajo. */
@Component({
  selector: 'app-alertas-inventario',
  imports: [ReactiveFormsModule],
  templateUrl: './alertas-inventario.component.html'
})
export class AlertasInventarioComponent implements OnInit {
  private inventarioService = inject(InventarioService);

  alertas: AlertaInventario[] = [];
  formulariosUmbral = new FormGroup({});
  cargando = true;
  error = false;
  guardandoId: number | null = null;
  mensajeGeneral: string | null = null;
  mensajeGeneralEsError = false;
  mensajesExito = new Map<number, string>();
  mensajesError = new Map<number, string>();

  /** Carga las alertas al entrar al dashboard. */
  ngOnInit(): void {
    this.cargarAlertas();
  }

  /** Recarga las alertas y reconstruye los formularios de umbral. */
  cargarAlertas(limpiarMensajes = true): void {
    this.cargando = true;
    this.error = false;
    if (limpiarMensajes) {
      this.mensajeGeneral = null;
      this.mensajeGeneralEsError = false;
      this.mensajesExito.clear();
      this.mensajesError.clear();
    }

    this.inventarioService.obtenerAlertas().subscribe({
      next: (alertas) => {
        this.alertas = alertas;
        this.construirFormularios();
        this.cargando = false;
      },
      error: () => {
        this.alertas = [];
        this.error = true;
        this.cargando = false;
      }
    });
  }

  /** Devuelve el control del umbral asociado a un medicamento. */
  obtenerControl(medicamentoId: number): FormControl<number | null> | null {
    return this.formulariosUmbral.get(String(medicamentoId)) as FormControl<number | null> | null;
  }

  /** Devuelve el mensaje de éxito de la última actualización de un medicamento. */
  mensajeExito(medicamentoId: number): string | undefined {
    return this.mensajesExito.get(medicamentoId);
  }

  /** Devuelve el mensaje de error de la última actualización de un medicamento. */
  mensajeError(medicamentoId: number): string | undefined {
    return this.mensajesError.get(medicamentoId);
  }

  /** Valida y guarda el nuevo umbral de una fila, recargando la lista al terminar. */
  guardarUmbral(alerta: AlertaInventario): void {
    const control = this.obtenerControl(alerta.medicamentoId);
    this.mensajeGeneral = null;
    this.mensajesExito.delete(alerta.medicamentoId);
    this.mensajesError.delete(alerta.medicamentoId);

    if (!control || control.invalid) {
      control?.markAsTouched();
      this.mensajesError.set(alerta.medicamentoId, 'Ingrese un umbral mayor o igual a 0.');
      return;
    }

    const nuevoUmbral = Number(control.value);
    this.guardandoId = alerta.medicamentoId;
    this.inventarioService.actualizarUmbral(alerta.medicamentoId, nuevoUmbral).subscribe({
      next: () => {
        this.guardandoId = null;
        this.mensajeGeneral = 'Umbral actualizado correctamente.';
        this.mensajeGeneralEsError = false;
        this.mensajesExito.set(alerta.medicamentoId, 'Umbral actualizado correctamente.');
        this.cargarAlertas(false);
      },
      error: () => {
        this.guardandoId = null;
        this.mensajeGeneral = 'No se pudo actualizar el umbral.';
        this.mensajeGeneralEsError = true;
        this.mensajesError.set(alerta.medicamentoId, 'No se pudo actualizar el umbral.');
      }
    });
  }

  /** Crea un control validado por fila usando el umbral vigente como valor inicial. */
  private construirFormularios(): void {
    this.formulariosUmbral = new FormGroup({});
    for (const alerta of this.alertas) {
      this.formulariosUmbral.addControl(
        String(alerta.medicamentoId),
        new FormControl(alerta.umbralMinimo, [Validators.required, Validators.min(0)])
      );
    }
  }
}
