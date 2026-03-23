package br.com.pdv.util;

import br.com.pdv.model.Usuario;

/**
 * Sessão global do usuário logado.
 * Singleton simples — armazena o usuário autenticado durante a sessão.
 */
public class Sessao {

    private static Usuario usuarioAtual;

    private Sessao() {}

    public static void iniciar(Usuario usuario) {
        usuarioAtual = usuario;
        LogUtil.info(Sessao.class, "Sessão iniciada: " + usuario.getNome()
                + " [" + usuario.getPerfil() + "]");
    }

    public static void encerrar() {
        LogUtil.info(Sessao.class, "Sessão encerrada: "
                + (usuarioAtual != null ? usuarioAtual.getNome() : "?"));
        usuarioAtual = null;
    }

    public static Usuario getUsuario() { return usuarioAtual; }

    public static boolean isLogado() { return usuarioAtual != null; }

    // ── Verificações de perfil ──────────────────────────────────────────────

    public static boolean isAdmin()    { return temPerfil("ADMIN"); }
    public static boolean isGerente()  { return temPerfil("ADMIN") || temPerfil("GERENTE"); }
    public static boolean isOperador() { return usuarioAtual != null; } // todos logados

    private static boolean temPerfil(String perfil) {
        return usuarioAtual != null
               && perfil.equalsIgnoreCase(usuarioAtual.getPerfil());
    }

    /** Retorna o perfil como string legível. */
    public static String getPerfilLabel() {
        if (usuarioAtual == null) return "";
        return switch (usuarioAtual.getPerfil().toUpperCase()) {
            case "ADMIN"    -> "Administrador";
            case "GERENTE"  -> "Gerente";
            case "OPERADOR" -> "Operador";
            default         -> usuarioAtual.getPerfil();
        };
    }
}
