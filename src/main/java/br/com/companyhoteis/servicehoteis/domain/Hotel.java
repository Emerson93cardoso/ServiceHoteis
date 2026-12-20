package br.com.companyhoteis.servicehoteis.domain;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record Hotel(
        Long id,
        @NotEmpty(message = "Favor inserir o nome") @Size(max = 255) String nome,
        @NotEmpty(message = "Favor inserir o email") @Size(max = 255) String email,
        @NotNull(message = "Favor inserir o telefone") @Size(max = 255) String telefone) {
}
