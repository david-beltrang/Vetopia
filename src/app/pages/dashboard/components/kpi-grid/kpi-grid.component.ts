import { Component, DestroyRef, OnInit, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { KpiCardComponent } from '../kpi-card/kpi-card.component';
import { TratamientoService } from '../../../../service/tratamiento.service';
import { VeterinarioService } from '../../../../service/veterinario.service';
import { NavigationEnd, Router } from '@angular/router';
import { filter } from 'rxjs';
import { DashboardService } from '../../../../service/dashboard.service';
import { DashboardKpis } from '../../../../models/dashboard-kpis.model';

@Component({
  selector: 'app-kpi-grid',
  imports: [CommonModule, KpiCardComponent],
  templateUrl: './kpi-grid.component.html'
})
// Carga y presenta los indicadores del dashboard
export class KpiGridComponent implements OnInit {
  totalTratamientosAplicados = 0;
  veterinariosActivos = 0;
  veterinariosInactivos = 0;
  totalMascotas = 0;
  mascotasEnTratamiento = 0;
  tratamientosUltimoMes = 0;
  ventasTotales = 0;
  gananciasTotales = 0;
  mensajeError = '';
  private tratamientoService = inject(TratamientoService);
  private veterinarioService = inject(VeterinarioService);
  private router = inject(Router);
  private dashboardService = inject(DashboardService);
  private destroyRef = inject(DestroyRef);
  private readonly mensajeErrorCarga = 'No se pudieron cargar los indicadores.';

  ngOnInit(): void {
    this.cargarDatos();
    // Se destruye con el componente (takeUntilDestroyed): sin esto, cada
    // navegación acumulaba un listener nuevo de router.events.
    this.router.events.pipe(
      filter(event => event instanceof NavigationEnd),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(() => {
      this.cargarDatos();
    });
  }

  // Carga los datos de los KPIs desde los servicios correspondientes
  cargarDatos(): void {
    this.mensajeError = '';
    this.dashboardService.obtenerKpis().subscribe({
      // Actualiza los valores de los KPIs al recibir la respuesta del servicio
      next: (kpis: DashboardKpis) => {
        this.totalMascotas = kpis.totalMascotas;
        this.mascotasEnTratamiento = kpis.mascotasEnTratamiento;
        this.tratamientosUltimoMes = kpis.tratamientosUltimoMes;
        this.ventasTotales = kpis.ventasTotales;
        this.gananciasTotales = kpis.gananciasTotales;
      },
      error: () => { this.mensajeError = this.mensajeErrorCarga; }
    });
    // Obtiene el total de tratamientos aplicados y actualiza la propiedad correspondiente
    this.tratamientoService.obtenerTotalTratamientosAplicados().subscribe({
      next: (total) => {
        this.totalTratamientosAplicados = total;
      },
      error: () => { this.mensajeError = this.mensajeErrorCarga; }
    });
    // Obtiene el total de veterinarios activos e inactivos y actualiza las propiedades correspondientes
    this.veterinarioService.contarVeterinariosActivos().subscribe({
      next: (total) => {
        this.veterinariosActivos = total;
      },
      error: () => { this.mensajeError = this.mensajeErrorCarga; }
    });
    // Obtiene el total de veterinarios inactivos y actualiza las propiedades correspondientes
    this.veterinarioService.contarVeterinariosInactivos().subscribe({
      next: (total) => {
        this.veterinariosInactivos = total;
      },
      error: () => { this.mensajeError = this.mensajeErrorCarga; }
    });
  }

  // Formatea un valor numérico como moneda en formato colombiano
  formatoMoneda(valor: number): string {
    return new Intl.NumberFormat('es-CO', {
      style: 'currency',
      currency: 'COP',
      maximumFractionDigits: 0
    }).format(valor);
  }
}
