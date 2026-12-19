import { Component, OnInit, inject, input, output } from '@angular/core';
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Dueno } from '../../models/dueno.model';

@Component({
  selector: 'app-formulario-cliente',
  imports: [ReactiveFormsModule],
  templateUrl: './formulario-cliente.component.html'
})
export class FormularioClienteComponent implements OnInit {
  guardar = output<Dueno>();
  cancelar = output<void>();
  cliente = input<Dueno>();

  private route = inject(ActivatedRoute);

  esEdicion = false;
  id = 0;
  private original?: Dueno;

  clienteForm = new FormGroup({
    cedula: new FormControl('', [
      Validators.required,
      Validators.pattern('^[0-9]+$'),
      Validators.maxLength(10)
    ]),
    nombre: new FormControl('', [
      Validators.required,
      Validators.minLength(3)
    ]),
    correo: new FormControl('', [
      Validators.required,
      Validators.email
    ]),
    celular: new FormControl('', [
      Validators.required,
      Validators.pattern('^[0-9]+$'),
      Validators.maxLength(10)
    ]),
    contrasena: new FormControl('', [
      Validators.required,
      Validators.minLength(4)
    ])
  });

  ngOnInit(): void {
    const idParam = this.route.snapshot.params['id'];

    if (idParam) {
      this.esEdicion = true;
      this.id = Number(idParam);
    }

    // En edición la contraseña es opcional: vacía significa "conservar la
    // actual". En alta sigue siendo obligatoria.
    this.clienteForm.get('contrasena')?.setValidators(
      this.esEdicion
        ? [Validators.minLength(4)]
        : [Validators.required, Validators.minLength(4)]
    );

    const cliente = this.cliente();
    if (cliente) {
      this.original = cliente;
      // La contraseña ya no viaja en el DTO: el campo queda vacío en edición.
      this.clienteForm.patchValue({
        cedula: cliente.cedula,
        nombre: cliente.nombre,
        correo: cliente.correo,
        celular: cliente.celular
      });
    }
  }

  onGuardar(): void {
    if (this.clienteForm.invalid) return;

    const formVal = this.clienteForm.value;
    const dueno: Dueno = {
      cedula: formVal.cedula ?? '',
      nombre: formVal.nombre ?? '',
      correo: formVal.correo ?? '',
      celular: formVal.celular ?? '',
      contrasena: formVal.contrasena ?? ''
    };

    // En altas no se envía id: si llega 0, JPA cree que es una edición.
    if (this.esEdicion || this.id > 0) {
      dueno.id = this.id;
    }

    this.guardar.emit(dueno);
  }

  onCancelar(): void {
    this.cancelar.emit();
  }
}