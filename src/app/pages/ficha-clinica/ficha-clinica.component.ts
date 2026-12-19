import { Component, OnInit, ViewChild, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { combineLatest, map, mergeMap, of } from 'rxjs';
import { MascotaService } from '../../service/mascota.service';
import { DuenoService } from '../../service/dueno.service';
import { VeterinarioService } from '../../service/veterinario.service';
import { TratamientoService } from '../../service/tratamiento.service';
import { Mascota } from '../../models/mascota.model';
import { Dueno } from '../../models/dueno.model';
import { Veterinario } from '../../models/veterinario.model';
import { TratamientoDetalle } from '../../models/ficha-clinica.model';
import { HeaderVeterinarioComponent } from './components/header-veterinario/header-veterinario.component';
import { EstadoPacienteComponent } from './components/estado-paciente/estado-paciente.component';
import { DatosMascotaComponent } from './components/datos-mascota/datos-mascota.component';
import { DatosPropietarioComponent } from './components/datos-propietario/datos-propietario.component';
import { HistorialMedicoComponent } from './components/historial-medico/historial-medico.component';
import { FooterPortalComponent } from '../../utils/footer-portal/footer-portal.component';
import { CuentaMascotaComponent } from './components/cuenta-mascota/cuenta-mascota.component';
import { FacturasMascotaComponent } from './components/facturas-mascota/facturas-mascota.component';
import { Factura } from '../../models/facturacion.model';
import { BotonExportarComponent } from '../../utils/boton-exportar/boton-exportar.component';
import { FormatoReporte } from '../../models/reportes.model';
import { ReportesService } from '../../service/reportes.service';

@Component({
  selector: 'app-ficha-clinica',
  imports: [
    HeaderVeterinarioComponent,
    EstadoPacienteComponent,
    DatosMascotaComponent,
    DatosPropietarioComponent,
    HistorialMedicoComponent,
    CuentaMascotaComponent,
    FacturasMascotaComponent,
    FooterPortalComponent,
    BotonExportarComponent
  ],
  templateUrl: './ficha-clinica.component.html'
})
export class FichaClinicaComponent implements OnInit {
  mascotaSeleccionada?: Mascota;
  veterinario?: Veterinario;
  propietarioSeleccionado?: Dueno;
  historialSeleccionado: TratamientoDetalle[] = [];

  veterinarioId = 0;
  cargando: boolean = true;
  mensajeError = '';
  mensajeReporte = '';

  @ViewChild(FacturasMascotaComponent) facturasComponente?: FacturasMascotaComponent;

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private mascotaService = inject(MascotaService);
  private duenoService = inject(DuenoService);
  private veterinarioService = inject(VeterinarioService);
  private tratamientoService = inject(TratamientoService);
  private reportesService = inject(ReportesService);

  ngOnInit(): void {
    this.veterinarioId = Number(this.route.snapshot.queryParamMap.get('veterinarioId')) || 0;

    const idParam = this.route.snapshot.params['id'];
    if (idParam) {
      this.cargarFicha(Number(idParam));
    } else {
      this.cargando = false;
      this.mensajeError = 'Parámetros inválidos';
    }
  }

  /** Descarga el historial clínico de la mascota en el formato elegido. */
  exportarHistorial(formato: FormatoReporte): void {
    if (!this.mascotaSeleccionada?.id) {
      return;
    }
    this.mensajeReporte = '';
    this.reportesService.descargarHistorial(this.mascotaSeleccionada.id, formato).subscribe({
      error: (error: Error) => { this.mensajeReporte = error.message; }
    });
  }

  private cargarFicha(id: number): void {
    // Espera los datos de la mascota y veterinario antes de cargar el historial.
    // El dueño ya no viene dentro de la mascota, así que se consulta por su id.
    combineLatest({
      mascota: this.mascotaService.obtenerMascotaPorId(id),
      veterinario: this.veterinarioService.obtenerVeterinarioOpcional(this.veterinarioId)
    }).pipe(
      mergeMap(({ mascota, veterinario }) =>
        combineLatest({
          historial: this.tratamientoService.listarHistorialDeMascota(id),
          propietario: mascota.duenoId != null
            ? this.duenoService.obtenerDuenoPorId(mascota.duenoId)
            : of<Dueno | undefined>(undefined)
        }).pipe(
          map(({ historial, propietario }) => ({ mascota, veterinario, historial, propietario }))
        )
      )
    ).subscribe({
      next: ({ mascota, veterinario, historial, propietario }) => {
        this.mascotaSeleccionada = mascota;
        this.veterinario = veterinario;
        this.propietarioSeleccionado = propietario;
        this.historialSeleccionado = historial;
        this.cargando = false;
      },
      error: () => this.router.navigate(['/error'])
    });
  }

  /** Tras el alta, refleja el estado inactivo y actualiza el historial de facturas. */
  onAltaEmitida(factura: Factura): void {
    if (this.mascotaSeleccionada) {
      this.mascotaSeleccionada = {
        ...this.mascotaSeleccionada,
        estado: 'Inactivo',
        fechaAlta: factura.fechaAlta
      };
    }
    this.facturasComponente?.cargarFacturas();
  }

  onEstadoCambiado(mascota: Mascota): void {
    if (mascota.id == null) return;

    this.mascotaService.cambiarEstado(mascota.id, mascota.estado).subscribe({
      next: () => { this.mascotaSeleccionada = mascota; },
      error: (err) => {
        this.mensajeError = 'No se pudo cambiar el estado del paciente'
          + (err?.error?.message ? `: ${err.error.message}` : '.');
      }
    });
  }

  navigateToMascotas(): void {
    this.router.navigate(['/veterinario/mascotas'], { queryParams: { veterinarioId: this.veterinarioId } });
  }
}
