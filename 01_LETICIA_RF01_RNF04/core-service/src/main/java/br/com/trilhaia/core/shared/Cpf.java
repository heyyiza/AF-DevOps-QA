package br.com.trilhaia.core.shared;

/** Utilitarios de CPF. RNF03: o CPF nunca sai da API completo. */
public final class Cpf {

    private Cpf() { }

    public static String somenteDigitos(String cpf) {
        return cpf == null ? "" : cpf.replaceAll("\\D", "");
    }

    /** 12345678901 -> ***.***.***-01 */
    public static String mascarar(String cpf) {
        String d = somenteDigitos(cpf);
        if (d.length() != 11) {
            return "***.***.***-**";
        }
        return "***.***.***-" + d.substring(9);
    }

    public static String mascarar(String cpf) {
        if (cpf == null) return "***.***.***-**";
        String digits = cpf.replaceAll("\\D", "");
        if (digits.length() != 11) return "***.***.***-**";
        return "***." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-**";
    }
}
