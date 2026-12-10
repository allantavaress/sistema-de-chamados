package br.com.chamados.usuario.dto;

import java.time.Instant;

import br.com.chamados.comum.cpf.Cpf;
import br.com.chamados.usuario.Perfil;
import br.com.chamados.usuario.Usuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UsuarioDtos {

    /** Regra de senha compartilhada: 8+ caracteres com letras e números. */
    public static final String SENHA_REGEX = "^(?=.*[A-Za-z])(?=.*\\d).{8,72}$";
    public static final String SENHA_MENSAGEM = "A senha deve ter de 8 a 72 caracteres, com letras e números";

    private UsuarioDtos() {
    }

    public record UsuarioResponse(Long id, String nome, String cpf, Perfil perfil, boolean ativo, Instant criadoEm) {

        public static UsuarioResponse de(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNome(), u.getCpf(), u.getPerfil(), u.isAtivo(),
                    u.getCriadoEm());
        }
    }

    /** Versão enxuta, sem dados pessoais, usada dentro de chamados e comentários. */
    public record UsuarioResumo(Long id, String nome, Perfil perfil) {

        public static UsuarioResumo de(Usuario u) {
            return u == null ? null : new UsuarioResumo(u.getId(), u.getNome(), u.getPerfil());
        }
    }

    public record CriarUsuarioRequest(
            @NotBlank @Size(min = 3, max = 120) String nome,
            @NotBlank @Cpf String cpf,
            @NotBlank @Pattern(regexp = SENHA_REGEX, message = SENHA_MENSAGEM) String senha,
            @NotNull Perfil perfil) {
    }

    public record AtualizarUsuarioRequest(
            @Size(min = 3, max = 120) String nome,
            Perfil perfil,
            Boolean ativo) {
    }

    public record RedefinirSenhaRequest(
            @NotBlank @Pattern(regexp = SENHA_REGEX, message = SENHA_MENSAGEM) String novaSenha) {
    }
}
