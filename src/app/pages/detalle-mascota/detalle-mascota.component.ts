import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { map, mergeMap } from 'rxjs';
import { MascotaService } from '../../service/mascota.service';
import { TratamientoService } from '../../service/tratamiento.service';
import { Mascota } from '../../models/mascota.model';
import { TratamientoDetalle } from '../../models/ficha-clinica.model';
import { HeaderClienteComponent } from '../../utils/header-cliente/header-cliente.component';
import { FooterPortalComponent } from '../../utils/footer-portal/footer-portal.component';
import { PanelFotoMascotaComponent } from './components/panel-foto-mascota/panel-foto-mascota.component';
import { DatosMascotaClienteComponent } from './components/datos-mascota-cliente/datos-mascota-cliente.component';
import { HistorialMascotaComponent } from './components/historial-mascota/historial-mascota.component';
import { MascotaNoEncontradaComponent } from './components/mascota-no-encontrada/mascota-no-encontrada.component';
import { FacturasMascotaComponent } from '../ficha-clinica/components/facturas-mascota/facturas-mascota.component';
import { BotonExportarComponent } from '../../utils/boton-exportar/boton-exportar.component';
import { FormatoReporte } from '../../models/reportes.model';
import { ReportesService } from '../../service/reportes.service';

@Component({
  selector: 'app-detalle-mascota',
  imports: [
    HeaderClienteComponent,
    FooterPortalComponent,
    PanelFotoMascotaComponent,
    DatosMascotaClienteComponent,
    HistorialMascotaComponent,
    FacturasMascotaComponent,
    MascotaNoEncontradaComponent,
    BotonExportarComponent
  ],
  templateUrl: './detalle-mascota.component.html'
})
export class DetalleMascotaComponent implements OnInit {
  duenoId = 0;
  mascota?: Mascota;
  historial: TratamientoDetalle[] = [];
  mensajeError = 'No encontramos ninguna mascota registrada.';
  mensajeReporte = '';
  cargando = true;

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private mascotaService = inject(MascotaService);
  private tratamientoService = inject(TratamientoService);
  private reportesService = inject(ReportesService);

  ngOnInit(): void {
    const params = this.route.snapshot.queryParamMap;
    this.duenoId = Number(params.get('duenoId')) || 0;

    const idParam = params.get('id');
    if (!idParam) {
      this.mensajeError = 'Parámetros inválidos';
      this.cargando = false;
      return;
    }

    this.cargarMascota(Number(idParam));
  }

  /** Descarga el historial de la mascota; el backend valida la propiedad del cliente. */
  exportarHistorial(formato: FormatoReporte): void {
    if (!this.mascota?.id) {
      return;
    }
    this.mensajeReporte = '';
    this.reportesService.descargarHistorial(this.mascota.id, formato).subscribe({
      error: (error: Error) => { this.mensajeReporte = error.message; }
    });
  }

  private cargarMascota(id: number): void {
    this.mascotaService.obtenerMascotaPorId(id).pipe(
      mergeMap(mascota =>
        this.tratamientoService.listarHistorialDeMascota(id).pipe(
          map(historial => ({ mascota, historial }))
        )
      )
    ).subscribe({
      next: ({ mascota, historial }) => {
        this.mascota = mascota;
        this.historial = historial;
        this.cargando = false;
      },
      error: (err) => {
        // 404: la mascota no existe (o no es del cliente); se muestra el
        // mensaje en pantalla en lugar de la página de error genérica.
        this.mensajeError = err?.status === 404
          ? 'No encontramos ninguna mascota registrada.'
          : 'No se pudo cargar la información de la mascota.';
        this.cargando = false;
      }
    });
  }

  volverMascotas(): void {
    this.router.navigate(['/cliente/mascotas'], { queryParams: { duenoId: this.duenoId } });
  }
}
