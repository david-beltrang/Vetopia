import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { HeaderClienteComponent } from '../../../utils/header-cliente/header-cliente.component';
import { FooterPortalComponent } from '../../../utils/footer-portal/footer-portal.component';
import { CobroService } from '../../../service/cobro.service';
import { CuentaCobro } from '../../../models/cobro.model';

/** Listado de cuentas de cobro del cliente autenticado. */
@Component({
  selector: 'app-listar-cuentas-cliente',
  imports: [CurrencyPipe, DatePipe, HeaderClienteComponent, FooterPortalComponent],
  templateUrl: './listar-cuentas-cliente.component.html'
})
export class ListarCuentasClienteComponent implements OnInit {
  duenoId = Number(localStorage.getItem('userId')) || 0;
  cuentas: CuentaCobro[] = [];
  cargando = true;
  error = false;

  private cobroService = inject(CobroService);
  private router = inject(Router);

  ngOnInit(): void {
    this.cobroService.listarDelCliente().subscribe({
      next: (cuentas) => {
        this.cuentas = cuentas;
        this.cargando = false;
      },
      error: () => {
        this.error = true;
        this.cargando = false;
      }
    });
  }

  verDetalle(facturaId: number): void {
    this.router.navigate(['/cliente/cuentas', facturaId]);
  }

  volverMascotas(): void {
    this.router.navigate(['/cliente/mascotas'], { queryParams: { duenoId: this.duenoId } });
  }
}
