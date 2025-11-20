package com.example.clase13_eurekaclient_addition;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/validar")
public class ValidationServiceController {

    @GetMapping("/dni/{dni}")
    public ValidationResponse validarDni(@PathVariable("dni") String dni) {
        boolean esValido = dni != null && dni.matches("\\d{8}");
        String mensaje = esValido
                ? "DNI válido"
                : "El DNI no tiene un formato válido (debe tener 8 dígitos)";

        return new ValidationResponse(esValido, mensaje);
    }

    @GetMapping("/correo/{correo}")
    public ValidationResponse validarCorreo(@PathVariable("correo") String correo) {
        boolean esValido = correo != null && correo.endsWith("@pucp.edu.pe");
        String mensaje = esValido
                ? "Correo válido"
                : "El correo no pertenece al dominio permitido (@pucp.edu.pe)";

        return new ValidationResponse(esValido, mensaje);
    }

    // DTO simple para la respuesta
    public static class ValidationResponse {
        private boolean valido;
        private String mensaje;

        public ValidationResponse(boolean valido, String mensaje) {
            this.valido = valido;
            this.mensaje = mensaje;
        }

        public boolean isValido() {
            return valido;
        }

        public String getMensaje() {
            return mensaje;
        }
    }
}