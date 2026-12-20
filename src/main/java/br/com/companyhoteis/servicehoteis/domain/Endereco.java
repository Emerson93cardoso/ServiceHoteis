package br.com.companyhoteis.servicehoteis.domain;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record Endereco(
        Long id,
        Long idHotel,
        @NotEmpty @Size(max = 255) String logradouro,
        @NotNull Integer numero,
        @NotEmpty @Size(max = 255) String complemento,
        @NotEmpty @Size(max = 255) String estado,
        @NotEmpty @Size(max = 255) String uf,
        @NotEmpty @Size(max = 255) String cep) {
}
