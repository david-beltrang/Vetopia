/** Momentos de negocio que generan una notificación por correo. */
export type TipoNotificacion =
  | 'MASCOTA_REGISTRADA'
  | 'TRATAMIENTO_APLICADO'
  | 'MASCOTA_ALTA';

/** Resultado del intento de envío de una notificación. */
export type EstadoNotificacion = 'PENDIENTE' | 'ENVIADO' | 'FALLIDO' | 'OMITIDO';

/** Representación REST de la bitácora de correos. */
export interface Notificacion {
  id: number;
  tipo: TipoNotificacion;
  estado: EstadoNotificacion;
  destinatario: string | null;
  asunto: string;
  mascotaId: number;
  mascotaNombre: string;
  referenciaId: number | null;
  fechaCreacion: string;
  fechaEnvio: string | null;
  intentos: number;
  mensajeError: string | null;
}
