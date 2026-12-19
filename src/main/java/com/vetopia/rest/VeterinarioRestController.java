package com.vetopia.rest;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;

import com.vetopia.dto.VeterinarioDTO;
import com.vetopia.entities.UserEntity;
import com.vetopia.entities.Veterinario;
import com.vetopia.repository.UserRepository;
import com.vetopia.security.CustomUserDetailService;
import com.vetopia.security.JWTAuthenticationFilter;
import com.vetopia.security.JWTGenerator;
import com.vetopia.service.veterinario.VeterinarioService;

// Controlador REST de veterinarios. Lo usa el frontend sobre todo para mostrar
// el nombre en el header del portal; se deja el CRUD completo por simetría.
@RestController
@RequestMapping("/veterinario")
@CrossOrigin(origins = "http://localhost:4200")
public class VeterinarioRestController {

    @Autowired
    private VeterinarioService veterinarioService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomUserDetailService customUserDetailService;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired 
    JWTGenerator jwtGenerator; 

    //http://localhost:8090/veterinario/all
    // Se deja el CRUD completo por simetría, aunque el frontend solo usa listar y buscarPorId
    @Operation(summary = "Lista todos los veterinarios")
    @GetMapping("/all")
    public ResponseEntity<List<Veterinario>> listar() {

        List<Veterinario> veterinarios = veterinarioService.listarVeterinarios();

        ResponseEntity<List<Veterinario>> response = new ResponseEntity<>(veterinarios, HttpStatus.OK);

        return response;
    }

    //http://localhost:8090/veterinario/1
    // Se deja el CRUD completo por simetría, aunque el frontend solo usa listar y buscarPorId
    @Operation(summary = "Obtiene un veterinario por su id")
    @GetMapping("/{id}")
    public ResponseEntity<Veterinario> buscarPorId(@PathVariable Long id) {

        Veterinario veterinario = veterinarioService.obtenerVeterinarioPorId(id);

        return new ResponseEntity<>(veterinario, HttpStatus.OK);
    }

    @GetMapping("/details")
    public ResponseEntity<VeterinarioDTO> buscarVeterinario(){

        Veterinario veterinario = veterinarioService.obtenerPorCorreo(
            SecurityContextHolder.getContext().getAuthentication().getName()
        );

        if (veterinario == null) {
            return new ResponseEntity<VeterinarioDTO>(HttpStatus.NOT_FOUND);
        }
        return new ResponseEntity<VeterinarioDTO>(VeterinarioDTO.from(veterinario), HttpStatus.OK);
    }

    //http://localhost:8090/veterinario/login
    @PostMapping("/login")
    public ResponseEntity loginVeterinario(@RequestBody Veterinario veterinario) {

        Authentication authentication = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(veterinario.getCorreo(), veterinario.getContrasena())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String token = jwtGenerator.generateToken(authentication);

        return new ResponseEntity<String>(token, HttpStatus.OK);
    }

    //http://localhost:8090/veterinario
    // Se crea el usuario de credenciales, el service asigna el id y se devuelve
    // el DTO para reutilizarlo en Angular. Se limpia el id entrante para que
    // siempre sea un alta y no una actualización. Transaccional: si el alta
    // falla, se revierte también el usuario de credenciales.
    @Operation(summary = "Registra un nuevo veterinario")
    @PostMapping
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity agregar(@RequestBody Veterinario veterinario) {

        if (userRepository.existsByUsername(veterinario.getCorreo())) {
            return new ResponseEntity<String>("Este veterinario ya existe", HttpStatus.BAD_REQUEST);
        }

        UserEntity userEntity = customUserDetailService.VeterinarioToUser(veterinario);
        veterinario.setUser(userEntity);
        Veterinario newVeterinario = veterinarioService.registrarVeterinario(veterinario);
    
        if(newVeterinario == null) {
            return new ResponseEntity<Veterinario>(newVeterinario, HttpStatus.BAD_REQUEST);
        }
        return new ResponseEntity<Veterinario>(newVeterinario, HttpStatus.CREATED);
    }

    //http://localhost:8090/veterinario/1
    // Merge defensivo: conserva el user de credenciales y la contraseña actual
    // salvo que el body traiga una nueva (el JSON no puede traer el user).
    @Operation(summary = "Actualiza un veterinario existente")
    @PutMapping("/{id}")
    public ResponseEntity<Veterinario> actualizar(@PathVariable Long id, @RequestBody Veterinario veterinario) {
        Veterinario existente = veterinarioService.obtenerVeterinarioPorId(id);
        existente.setCedula(veterinario.getCedula());
        existente.setNombre(veterinario.getNombre());
        existente.setCorreo(veterinario.getCorreo());
        existente.setEspecialidad(veterinario.getEspecialidad());
        existente.setUrlFoto(veterinario.getUrlFoto());
        if (veterinario.getContrasena() != null && !veterinario.getContrasena().isBlank()) {
            existente.setContrasena(veterinario.getContrasena());
        }
        veterinarioService.guardar(existente);
        return new ResponseEntity<>(existente, HttpStatus.OK);
    }

    //http://localhost:8090/veterinario/1/estado
    // Modificar el estado de un veterinario "Activo"-"Inactivo"
    @Operation(summary = "Cambia el estado de un veterinario")
    @PutMapping("/{id}/estado")
    public ResponseEntity<Veterinario> cambiarEstado(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        // Conserva los datos actuales y modifica únicamente el estado recibido.
        if (body == null || body.get("estado") == null || body.get("estado").isBlank()) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        Veterinario veterinario = veterinarioService.obtenerVeterinarioPorId(id);
        String estadoStr = body.get("estado");
        veterinario.setEstado(com.vetopia.entities.mascota.dominio_attr.DominioEstado.fromValor(estadoStr));
        veterinarioService.guardar(veterinario);
        return new ResponseEntity<>(veterinario, HttpStatus.OK);
    }

    //http://localhost:8090/veterinario/1
    // Se deja el CRUD completo por simetría, aunque el frontend solo usa listar y buscarPorId
    @Operation(summary = "Elimina un veterinario por su id")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        veterinarioService.eliminarVeterinario(id);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    //http://localhost:8090/veterinario/activos/count
    // Contar cuantos veterinarios hay activos
    @Operation(summary = "Cantidad de veterinarios activos")
    @GetMapping("/activos/count")
    public ResponseEntity<Long> contarActivos() {
        return new ResponseEntity<>(veterinarioService.contarVeterinariosActivos(), HttpStatus.OK);
    }

    //http://localhost:8090/veterinario/inactivos/count
    // Contar cuantos veterinarios hay inactivos
    @Operation(summary = "Cantidad de veterinarios inactivos")
    @GetMapping("/inactivos/count")
    public ResponseEntity<Long> contarInactivos() {
        return new ResponseEntity<>(veterinarioService.contarVeterinariosInactivos(), HttpStatus.OK);
    }

    //http://localhost:8090/veterinario/1/atenciones/count
    // Contar cantidad de tratamienots aplicados del veterinario
    @Operation(summary = "Cantidad de tratamientos aplicados por un veterinario")
    @GetMapping("/{id}/atenciones/count")
    public ResponseEntity<Long> contarAtenciones(@PathVariable Long id) {
        veterinarioService.obtenerVeterinarioPorId(id);
        return new ResponseEntity<>(veterinarioService.contarAtenciones(id), HttpStatus.OK);
    }
}
