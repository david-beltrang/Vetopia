import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { HeaderClienteComponent } from '../../../utils/header-cliente/header-cliente.component';
import { FooterPortalComponent } from '../../../utils/footer-portal/footer-portal.component';
import { CobroService } from '../../../service/cobro.service';
import { FacturacionService } from '../../../service/facturacion.service';
import { CuentaCobro } from '../../../models/cobro.model';

/** Detalle de una cuenta de cobro y acceso al pago simulado. */
@Component({
  selector: 'app-detalle-cuenta-cliente',
  imports: [CurrencyPipe, DatePipe, HeaderClienteComponent, FooterPortalComponent],
  templateUrl: './detalle-cuenta-cliente.component.html'
})
export class DetalleCuentaClienteComponent implements OnInit {
  duenoId = Number(localStorage.getItem('userId')) || 0;
  facturaId = 0;
  cuenta?: CuentaCobro;
  cargando = true;
  error = false;
  mensajeError = '';

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cobroService = inject(CobroService);
  private facturacionService = inject(FacturacionService);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('facturaId'));
    if (!id) {
      this.error = true;
      this.cargando = false;
      return;
    }
    this.facturaId = id;
    this.cobroService.obtenerDelCliente(id).subscribe({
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

  pagar(): void {
    this.router.navigate(['/cliente/pagos/simulado', this.facturaId]);
  }

  descargarFactura(): void {
    this.mensajeError = '';
    this.facturacionService.descargarPdf(this.facturaId).subscribe({
      error: () => { this.mensajeError = 'No se pudo descargar la factura.'; }
    });
  }

  descargarComprobante(): void {
    this.mensajeError = '';
    this.cobroService.descargarComprobante(this.facturaId).subscribe({
      error: () => { this.mensajeError = 'No se pudo descargar el comprobante.'; }
    });
  }

  volver(): void {
    this.router.navigate(['/cliente/cuentas']);
  }
}
