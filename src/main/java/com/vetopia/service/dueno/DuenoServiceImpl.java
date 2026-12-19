package com.vetopia.service.dueno;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vetopia.entities.Dueno;
import com.vetopia.entities.mascota.Mascota;
import com.vetopia.exception.ParametroInvalidoException;
import com.vetopia.exception.RecursoNoEncontradoException;
import com.vetopia.repository.DuenoRepository;
import com.vetopia.repository.CitaRepository;
import com.vetopia.repository.FacturaRepository;
import com.vetopia.repository.MascotaRepository;

// Esta clase implementa la interfaz DuenoService y define la lógica de negocio relacionada con dueños. Es el único punto al que los controladores acceden para obtener datos; a su vez, delega el acceso a datos en la capa repository.
@Service
public class DuenoServiceImpl implements DuenoService {

    //Inyección de dependencias
    @Autowired
    private DuenoRepository duenoRepository;

    @Autowired
    private MascotaRepository mascotaRepository;

    @Autowired
    private FacturaRepository facturaRepository;

    @Autowired
    private CitaRepository citaRepository;

    // Devuelve todos los dueños registrados
    @Override
    public List<Dueno> listarDuenos() {
        return duenoRepository.findAll();
    }

    // Obtiene un dueño validando previamente el identificador
    @Override
    public Dueno obtenerDuenoPorId(Long id) {
        // Validamos que el id no sea nulo antes de buscar el dueño en el repositorio
        if (id == null) {
            throw new ParametroInvalidoException("No se especificó el identificador del dueño.");
        }
        return duenoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró ningún dueño con el identificador " + id + "."));
    }

    // Busca un dueño por su cédula.
    @Override
    public Dueno obtenerPorCedula(String cedula) {
        if (cedula == null || cedula.isBlank()) {
            throw new ParametroInvalidoException("Debe indicar la cédula del dueño a buscar.");
        }
        return duenoRepository.findByCedula(cedula.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No se encontró ningún dueño con la cédula " + cedula + "."));
    }

    // Guarda un dueño nuevo. El id lo asigna la base de datos.
    @Override
    public void guardar(Dueno dueno) {
        if (dueno == null) {
            throw new ParametroInvalidoException("No se especificó el dueño a guardar.");
        }
        duenoRepository.save(dueno);
    }

    @Override
    public Dueno registrarClienteActivo(Dueno dueno) {
        if (dueno == null) {
            throw new ParametroInvalidoException("No se especificó el cliente a registrar.");
        }
        // El formulario envía id=0 en las altas. Si llega a save() con un id
        // no nulo, JPA lo trata como una actualización y falla con
        // StaleObjectStateException (Dueno#0). Aquí se normaliza a alta.
        if (dueno.getId() == null || dueno.getId() <= 0) {
            dueno.setId(null);
        }
        validarCamposCliente(dueno.getCedula(), dueno.getNombre(), dueno.getCorreo(),
                dueno.getContrasena(), dueno.getCelular());
        if (dueno.getContrasena() == null || dueno.getContrasena().isBlank()) {
            throw new ParametroInvalidoException("Todos los campos del cliente son obligatorios.");
        }
        if (duenoRepository.findByCedula(dueno.getCedula().trim()).isPresent()) {
            throw new ParametroInvalidoException("Ya existe un cliente con esa cédula.");
        }
        if (duenoRepository.findByCorreo(dueno.getCorreo().trim()).isPresent()) {
            throw new ParametroInvalidoException("Ya existe un cliente con ese correo.");
        }
        if (duenoRepository.existsByCelular(dueno.getCelular().trim())) {
            throw new ParametroInvalidoException("Ya existe un cliente con ese celular.");
        }
        return duenoRepository.save(dueno);
    }

    @Override
    public Dueno actualizarCliente(Long id, Dueno datos) {
        if (datos == null) {
            throw new ParametroInvalidoException("No se especificó el cliente a actualizar.");
        }
        // 404 si no existe; además conserva la entidad administrada con su user.
        Dueno existente = obtenerDuenoPorId(id);
        validarCamposCliente(datos.getCedula(), datos.getNombre(), datos.getCorreo(), null, datos.getCelular());
        // Duplicados, excluyendo el propio registro que se está editando.
        duenoRepository.findByCedula(datos.getCedula().trim())
                .filter(d -> !d.getId().equals(id))
                .ifPresent(d -> { throw new ParametroInvalidoException("Ya existe un cliente con esa cédula."); });
        duenoRepository.findByCorreo(datos.getCorreo().trim())
                .filter(d -> !d.getId().equals(id))
                .ifPresent(d -> { throw new ParametroInvalidoException("Ya existe un cliente con ese correo."); });
        // El celular no tiene consulta por id; se compara manualmente.
        duenoRepository.findAll().stream()
                .filter(d -> !d.getId().equals(id))
                .filter(d -> datos.getCelular().trim().equals(d.getCelular()))
                .findFirst()
                .ifPresent(d -> { throw new ParametroInvalidoException("Ya existe un cliente con ese celular."); });

        existente.setCedula(datos.getCedula().trim());
        existente.setNombre(datos.getNombre().trim());
        existente.setCorreo(datos.getCorreo().trim());
        existente.setCelular(datos.getCelular().trim());
        // La contraseña solo cambia si el formulario envió una nueva; el user
        // (credenciales JWT) nunca se toca: el JSON no puede traerlo.
        if (datos.getContrasena() != null && !datos.getContrasena().isBlank()) {
            if (datos.getContrasena().length() > 100) {
                throw new ParametroInvalidoException("La contraseña debe tener máximo 100 caracteres.");
            }
            existente.setContrasena(datos.getContrasena());
        }
        return duenoRepository.save(existente);
    }

    // Valida obligatorios y longitudes fijadas en las columnas de Dueno.
    // La contraseña se valida aparte: obligatoria en el alta, opcional en edición.
    private void validarCamposCliente(String cedula, String nombre, String correo, String contrasena, String celular) {
        if (cedula == null || cedula.isBlank() || nombre == null || nombre.isBlank()
                || correo == null || correo.isBlank() || celular == null || celular.isBlank()) {
            throw new ParametroInvalidoException("Todos los campos del cliente son obligatorios.");
        }
        if (cedula.trim().length() > 10) {
            throw new ParametroInvalidoException("La cédula debe tener máximo 10 dígitos.");
        }
        if (celular.trim().length() > 10) {
            throw new ParametroInvalidoException("El número de teléfono debe tener máximo 10 dígitos.");
        }
        if (nombre.trim().length() > 100) {
            throw new ParametroInvalidoException("El nombre debe tener máximo 100 caracteres.");
        }
        if (correo.trim().length() > 150) {
            throw new ParametroInvalidoException("El correo debe tener máximo 150 caracteres.");
        }
    }

    // Elimina un dueño y, en cascada, sus mascotas y tratamientos. Las facturas
    // se borran primero porque su FK a mascota no forma parte de esa cascada (AC19).
    // Las citas también se borran primero: su FK a dueño no tiene cascada.
    @Override
    @Transactional
    public void eliminarCliente(Long id) {
        Dueno dueno = obtenerDuenoPorId(id);
        for (Mascota mascota : mascotaRepository.findByDueno_Id(dueno.getId())) {
            facturaRepository.deleteByMascotaId(mascota.getId());
        }
        citaRepository.deleteByDuenoId(id);
        duenoRepository.deleteById(id);
    }

    // Busca un dueño por correo y contraseña para login
    @Override
    public Dueno obtenerPorCorreoYContrasena(String correo, String contrasena) {
        if (correo == null || correo.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new ParametroInvalidoException("Debe indicar el correo y la contraseña.");
        }
        return duenoRepository.findByCorreoIgnoreCaseAndContrasena(correo, contrasena);
    }

    // Busca un dueño por correo (para el endpoint /details del usuario autenticado)
    @Override
    public Dueno obtenerPorCorreo(String correo) {
        if (correo == null || correo.isBlank()) {
            throw new ParametroInvalidoException("Debe indicar el correo del dueño.");
        }
        return duenoRepository.findByCorreo(correo).orElse(null);
    }
}