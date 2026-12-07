package com.restauorder.service;

final class Validaciones {
    private Validaciones() {
    }

    static void validarId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Debe indicar un ID válido.");
        }
    }

    static String limpiarTexto(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
