package com.vetopia.notificaciones.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.vetopia.notificaciones.model.EstadoNotificacion;
import com.vetopia.notificaciones.model.NotificacionEmail;
import com.vetopia.notificaciones.model.TipoNotificacion;

/** Consultas de la bitácora de correos y de la política de reintentos. */
public interface NotificacionEmailRepository extends JpaRepository<NotificacionEmail, Long> {

    /** Lista notificaciones con filtros opcionales, ordenadas por fecha descendente. */
    @Query("SELECT n FROM NotificacionEmail n "
            + "WHERE (:estado IS NULL OR n.estado = :estado) "
            + "AND (:tipo IS NULL OR n.tipo = :tipo) "
            + "ORDER BY n.fechaCreacion DESC, n.id DESC")
    Page<NotificacionEmail> buscarConFiltros(@Param("estado") EstadoNotificacion estado,
            @Param("tipo") TipoNotificacion tipo, Pageable pageable);

    /** Indica si ya se envió (o está pendiente) un correo de tratamiento hoy. */
    boolean existsByMascotaIdAndTipoAndEstadoNotInAndFechaCreacionBetween(
            Long mascotaId, TipoNotificacion tipo, Collection<EstadoNotificacion> estadosExcluidos,
            LocalDateTime inicio, LocalDateTime fin);

    /** Consulta usada por las pruebas y por la limpieza de datos. */
    boolean existsByMascotaId(Long mascotaId);

    /** Elimina la bitácora de una mascota al limpiar pruebas. */
    void deleteByMascotaId(Long mascotaId);

    /** Fallos recientes que todavía tienen intentos disponibles. */
    List<NotificacionEmail> findByEstadoAndIntentosLessThanAndFechaCreacionAfter(
            EstadoNotificacion estado, int intentos, LocalDateTime fecha, Pageable pageable);
}
