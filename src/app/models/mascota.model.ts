import { Especie } from './enums/especie.enum';
import { Estado } from './enums/estado.enum';
import { Sexo } from './enums/sexo.enum';
import { Tratamiento } from './tratamiento.model';

export interface Mascota {
  id?: number;
  nombre: string;
  especie: Especie;
  raza: string;
  edad: number;
  sexo: Sexo;
  imagen?: string;
  pesoKg: number;
  color: string;
  fechaIngreso: string;
  /** Fecha de alta de la última hospitalización; ausente mientras está activa. */
  fechaAlta?: string;
  duenoId?: number;
  estado: Estado;
  tratamientos?: Tratamiento[];
}
