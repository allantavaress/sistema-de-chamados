package br.com.chamados.comum.cpf;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CpfUtilsTest {

    @ParameterizedTest
    @ValueSource(strings = {"52998224725", "529.982.247-25", "111.444.777-35", "12345678909"})
    void aceitaCpfsValidos(String cpf) {
        assertThat(CpfUtils.isValido(cpf)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"52998224724", "11111111111", "00000000000", "123", "abcdefghijk", ""})
    void rejeitaCpfsInvalidos(String cpf) {
        assertThat(CpfUtils.isValido(cpf)).isFalse();
    }

    @Test
    void rejeitaNulo() {
        assertThat(CpfUtils.isValido(null)).isFalse();
    }

    @Test
    void normalizaEMascara() {
        assertThat(CpfUtils.normalizar("529.982.247-25")).isEqualTo("52998224725");
        assertThat(CpfUtils.mascarar("52998224725")).isEqualTo("***.982.247-**");
    }
}
