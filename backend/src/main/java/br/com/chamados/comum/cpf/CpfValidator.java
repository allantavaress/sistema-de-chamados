package br.com.chamados.comum.cpf;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class CpfValidator implements ConstraintValidator<Cpf, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext context) {
        // null/vazio fica a cargo de @NotBlank
        return valor == null || valor.isBlank() || CpfUtils.isValido(valor);
    }
}
