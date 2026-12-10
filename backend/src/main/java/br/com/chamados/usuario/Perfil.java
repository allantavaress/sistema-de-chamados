package br.com.chamados.usuario;

public enum Perfil {
    CLIENTE,
    TECNICO,
    ADMIN;

    /** Técnicos e administradores formam a equipe de suporte. */
    public boolean isEquipe() {
        return this != CLIENTE;
    }
}
