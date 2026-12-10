package br.com.chamados.auth.dto;

import java.time.Instant;

import br.com.chamados.comum.cpf.Cpf;
import br.com.chamados.usuario.dto.UsuarioDtos;
import br.com.chamados.usuario.dto.UsuarioDtos.UsuarioResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank String cpf, @NotBlank String senha) {
    }

    public record RegistroRequest(
            @NotBlank @Size(min = 3, max = 120) String nome,
            @NotBlank @Cpf String cpf,
            @NotBlank @Pattern(regexp = UsuarioDtos.SENHA_REGEX, message = UsuarioDtos.SENHA_MENSAGEM) String senha) {
    }

    public record AlterarSenhaRequest(
            @NotBlank String senhaAtual,
            @NotBlank @Pattern(regexp = UsuarioDtos.SENHA_REGEX, message = UsuarioDtos.SENHA_MENSAGEM) String novaSenha) {
    }

    public record TokenResponse(String token, Instant expiraEm, UsuarioResponse usuario) {
    }
}
