package br.com.trilhaia.core.shared;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CpfTest {

    @Test
    void mascaraTodosOsDigitosExcetoOsDoisUltimos() {
        assertEquals("***.***.***-35", Cpf.mascarar("111.444.777-35"));
        assertEquals("***.***.***-35", Cpf.mascarar("11144477735"));
    }

    @Test
    void cpfInvalidoNuncaVaza() {
        assertEquals("***.***.***-**", Cpf.mascarar("123"));
        assertEquals("***.***.***-**", Cpf.mascarar(null));
    }

    @Test
    void deveMascararCpfParaProtegerDadosPessoais() {
        String mascarado = Cpf.mascarar("12345678901");
        org.junit.jupiter.api.Assertions.assertEquals("***.456.789-**", mascarado);
    }
}
