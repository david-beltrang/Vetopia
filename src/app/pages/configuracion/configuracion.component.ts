import { Component, OnInit, inject } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { HeaderAdminComponent } from '../../utils/header-admin/header-admin.component';
import { FooterPortalComponent } from '../../utils/footer-portal/footer-portal.component';
import { FacturacionService } from '../../service/facturacion.service';

/** Pantalla administrativa para consultar y cambiar la tarifa diaria. */
@Component({
  selector: 'app-configuracion',
  imports: [ReactiveFormsModule, HeaderAdminComponent, FooterPortalComponent],
  templateUrl: './configuracion.component.html'
})
export class ConfiguracionComponent implements OnInit {
  private facturacionService = inject(FacturacionService);

  adminId = Number(localStorage.getItem('userId')) || 0;
  formulario = new FormGroup({
    tarifaDiaria: new FormControl<number | null>(null, [Validators.required, Validators.min(0)])
  });
  cargando = true;
  guardando = false;
  mensaje: string | null = null;
  esError = false;
  urlFrontend = '';

  /** Carga la tarifa vigente y la URL de los correos al abrir la pantalla. */
  ngOnInit(): void {
    this.facturacionService.obtenerUrlFrontend().subscribe({
      next: ({ url }) => { this.urlFrontend = url; },
      error: () => { this.urlFrontend = 'No disponible'; }
    });
    this.facturacionService.obtenerTarifa().subscribe({
      next: ({ tarifaDiaria }) => {
        this.formulario.patchValue({ tarifaDiaria });
        this.cargando = false;
      },
      error: () => {
        this.cargando = false;
        this.mostrarMensaje('No se pudo cargar la tarifa diaria.', true);
      }
    });
  }

  /** Valida y guarda la nueva tarifa. */
  guardar(): void {
    this.mensaje = null;
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      this.mostrarMensaje('Ingrese una tarifa mayor o igual a 0.', true);
      return;
    }
    this.guardando = true;
    this.facturacionService.actualizarTarifa(Number(this.formulario.value.tarifaDiaria)).subscribe({
      next: () => {
        this.guardando = false;
        this.mostrarMensaje('Tarifa diaria actualizada correctamente.', false);
      },
      error: () => {
        this.guardando = false;
        this.mostrarMensaje('No se pudo actualizar la tarifa diaria.', true);
      }
    });
  }

  private mostrarMensaje(texto: string, error: boolean): void {
    this.mensaje = texto;
    this.esError = error;
  }
}
