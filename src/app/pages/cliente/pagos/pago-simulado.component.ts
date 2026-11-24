import { Component, OnInit, inject } from '@angular/core';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { HeaderClienteComponent } from '../../../utils/header-cliente/header-cliente.component';
import { FooterPortalComponent } from '../../../utils/footer-portal/footer-portal.component';
import { CobroService } from '../../../service/cobro.service';
import { ComprobantePago, CuentaCobro } from '../../../models/cobro.model';

/** Pasarela simulada: confirma el pago en el backend sin mover dinero. */
@Component({
  selector: 'app-pago-simulado',
  imports: [CurrencyPipe, DatePipe, HeaderClienteComponent, FooterPortalComponent],
  templateUrl: './pago-simulado.component.html'
})
export class PagoSimuladoComponent implements OnInit {
  duenoId = Number(localStorage.getItem('userId')) || 0;
  facturaId = 0;
  cuenta?: CuentaCobro;
  comprobante?: ComprobantePago;
  cargando = true;
  procesando = false;
  mensajeError = '';

  private route = inject(ActivatedRoute);
  private router = inject(Router);
  private cobroService = inject(CobroService);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('facturaId'));
    if (!id) {
      this.cargando = false;
      this.mensajeError = 'No se indicó la factura a pagar.';
      return;
    }
    this.facturaId = id;
    this.cobroService.obtenerDelCliente(id).subscribe({
      next: (cuenta) => {
        this.cuenta = cuenta;
        this.cargando = false;
      },
      error: () => {
        this.cargando = false;
        this.mensajeError = 'No se pudo cargar la cuenta de cobro.';
      }
    });
  }

  confirmarPago(): void {
    if (this.procesando || !this.cuenta?.puedePagar) {
      return;
    }
    this.procesando = true;
    this.mensajeError = '';
    this.cobroService.pagarSimulado(this.facturaId).subscribe({
      next: (comprobante) => {
        this.comprobante = comprobante;
        this.cuenta = {
          ...this.cuenta!,
          estadoCobro: 'PAGADA',
          puedePagar: false,
          referenciaPago: comprobante.referenciaPago,
          fechaPago: comprobante.fechaPago
        };
        this.procesando = false;
      },
      error: () => {
        this.procesando = false;
        this.mensajeError = 'No se pudo confirmar el pago simulado. Intente nuevamente.';
      }
    });
  }

  descargarComprobante(): void {
    this.cobroService.descargarComprobante(this.facturaId).subscribe({
      error: () => { this.mensajeError = 'No se pudo descargar el comprobante.'; }
    });
  }

  volver(): void {
    this.router.navigate(['/cliente/cuentas', this.facturaId]);
  }
}
