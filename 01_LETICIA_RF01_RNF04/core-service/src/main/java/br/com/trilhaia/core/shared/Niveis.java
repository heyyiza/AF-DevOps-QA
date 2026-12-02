package br.com.trilhaia.core.shared;

import java.util.List;

/** Niveis de competencia. Sao os mesmos rotulos produzidos pelo ml-service (contrato por valor, sem codigo compartilhado). */
public final class Niveis {

    public static final List<String> VALIDOS = List.of("INICIANTE", "INTERMEDIARIO", "AVANCADO");

    private Niveis() { }

    public static boolean valido(String nivel) {
        return nivel != null && VALIDOS.contains(nivel);
    }
}
