package com.vetopia.reportes.generador;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.reportes.model.FormatoReporte;

/** Factory: selecciona el Strategy de generación según el formato pedido. */
@Component
public class GeneradorReporteFactory {

    private final Map<FormatoReporte, GeneradorReporte> generadores;

    public GeneradorReporteFactory(List<GeneradorReporte> lista) {
        this.generadores = lista.stream()
                .collect(Collectors.toMap(GeneradorReporte::formato, Function.identity()));
    }

    /** Devuelve el generador del formato solicitado. */
    public GeneradorReporte obtener(FormatoReporte formato) {
        GeneradorReporte generador = generadores.get(formato);
        if (generador == null) {
            throw new ParametroInvalidoException("No hay generador para el formato " + formato + ".");
        }
        return generador;
    }
}
