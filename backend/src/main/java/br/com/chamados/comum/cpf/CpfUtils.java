package br.com.chamados.comum.cpf;

public final class CpfUtils {

    private CpfUtils() {
    }

    /** Remove pontos, traços e espaços. Retorna null se a entrada for null. */
    public static String normalizar(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    /** Valida tamanho, sequências repetidas e os dois dígitos verificadores. */
    public static boolean isValido(String cpf) {
        String digitos = normalizar(cpf);
        if (digitos == null || digitos.length() != 11 || digitos.chars().distinct().count() == 1) {
            return false;
        }
        return digitoVerificador(digitos, 9) == digitos.charAt(9) - '0'
                && digitoVerificador(digitos, 10) == digitos.charAt(10) - '0';
    }

    private static int digitoVerificador(String digitos, int quantidade) {
        int soma = 0;
        for (int i = 0; i < quantidade; i++) {
            soma += (digitos.charAt(i) - '0') * (quantidade + 1 - i);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
    }

    /** Ex.: 52998224725 -> ***.982.247-** */
    public static String mascarar(String cpf) {
        String d = normalizar(cpf);
        if (d == null || d.length() != 11) {
            return cpf;
        }
        return "***." + d.substring(3, 6) + "." + d.substring(6, 9) + "-**";
    }
}
