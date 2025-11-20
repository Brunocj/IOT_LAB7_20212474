package com.example.clase13_eurekaclient_calculator;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/registro")
public class RegisterController {

    private final ServiceValidationClient validationClient;
    private final CircuitBreakerFactory circuitBreakerFactory;

    @Autowired
    public RegisterController(ServiceValidationClient validationClient,
                              CircuitBreakerFactory circuitBreakerFactory) {
        this.validationClient = validationClient;
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    // DTO para el JSON de entrada: { "dni": "...", "correo": "..." }
    public static class RegistroRequest {
        private String dni;
        private String correo;

        public RegistroRequest() {
        }

        public String getDni() {
            return dni;
        }

        public void setDni(String dni) {
            this.dni = dni;
        }

        public String getCorreo() {
            return correo;
        }

        public void setCorreo(String correo) {
            this.correo = correo;
        }
    }

    @PostMapping
    public ResponseEntity<String> registrar(@RequestBody RegistroRequest request) {

        // Validación básica de entrada (por si viene algo nulo/vacío)
        if (request.getDni() == null || request.getDni().isBlank()
                || request.getCorreo() == null || request.getCorreo().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("DNI y correo son obligatorios");
        }

        CircuitBreaker breaker = circuitBreakerFactory.create("registro");

        // Circuit breaker para proteger la llamada al validacion-service
        return breaker.run(() -> {

            // 1) Validar DNI
            ServiceValidationClient.ValidationResponse dniResp = validationClient.validarDni(request.getDni());
            if (!dniResp.isValido()) {
                // Si falla la validación de DNI → 400 con el mensaje del microservicio
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(dniResp.getMensaje());
            }

            // 2) Validar correo
            ServiceValidationClient.ValidationResponse correoResp = validationClient.validarCorreo(request.getCorreo());
            if (!correoResp.isValido()) {
                // Si falla la validación de correo → 400 con el mensaje del microservicio
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(correoResp.getMensaje());
            }

            // 3) Si ambos son válidos → 200 OK
            return ResponseEntity.ok("Validación exitosa: DNI y correo OK");

        }, throwable -> {
            // Fallback si el validacion-service está caído / no responde
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("No se pudo validar en este momento. Intente nuevamente más tarde.");
        });
    }
}