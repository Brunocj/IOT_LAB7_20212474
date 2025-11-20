package com.example.clase13_eurekaclient_calculator;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "validacion-service")
public interface ServiceValidationClient {

    @GetMapping("/validar/dni/{dni}")
    ValidationResponse validarDni(@PathVariable("dni") String dni);

    @GetMapping("/validar/correo/{correo}")
    ValidationResponse validarCorreo(@PathVariable("correo") String correo);

    // DTO que mapea la respuesta del validacion-service
    // Debe tener los mismos nombres de campos que el JSON que retorna allá.
    class ValidationResponse {
        private boolean valido;
        private String mensaje;

        public ValidationResponse() {
        }

        public boolean isValido() {
            return valido;
        }

        public void setValido(boolean valido) {
            this.valido = valido;
        }

        public String getMensaje() {
            return mensaje;
        }

        public void setMensaje(String mensaje) {
            this.mensaje = mensaje;
        }
    }
}