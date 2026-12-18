package com.facturaarca.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClienteRequestDTO {

    @NotBlank(message = "El CUIT/CUIL es obligatorio")
    @Pattern(
            regexp = "^(\\d{2}-\\d{8}-\\d|\\d{7,11})$",
            message = "El CUIT/CUIL debe tener formato XX-XXXXXXXX-X o entre 7 y 11 dígitos"
    )
    private String cuitCuil;

    @NotBlank(message = "La denominación o razón social es obligatoria")
    @Size(max = 255, message = "La denominación no puede superar los 255 caracteres")
    private String denominacion;

    private Long condicionIvaId;
    private Long listaPrecioDefaultId;

    @Valid
    private ContactoRequestDTO contacto;

    @Valid
    private DomicilioRequestDTO domicilio;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ContactoRequestDTO {
        @Email(message = "El email de contacto no tiene un formato válido")
        @Size(max = 255, message = "El email no puede superar los 255 caracteres")
        private String email;

        @Size(max = 255, message = "El teléfono no puede superar los 255 caracteres")
        private String telefono;

        @Size(max = 255, message = "El celular no puede superar los 255 caracteres")
        private String celular;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DomicilioRequestDTO {
        @Size(max = 255, message = "La calle no puede superar los 255 caracteres")
        private String nombreCalle;

        @Size(max = 255, message = "La altura no puede superar los 255 caracteres")
        private String numeroCalle;
    }
}
