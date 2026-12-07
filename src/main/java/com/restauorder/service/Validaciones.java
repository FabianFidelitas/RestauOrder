package com.restauorder.service;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import org.springframework.web.multipart.MultipartFile;

public final class Validaciones {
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

    public static byte[] leerImagen(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;
        if (archivo.getSize() > 5L * 1024 * 1024) {
            throw new IllegalArgumentException("La imagen debe pesar como máximo 5 MB.");
        }
        try (var origen = archivo.getInputStream(); var entrada = ImageIO.createImageInputStream(origen)) {
            var lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) throw new IllegalArgumentException("Seleccione una imagen JPG o PNG.");
            var lector = lectores.next();
            try {
                lector.setInput(entrada, true, true);
                String formato = lector.getFormatName();
                if (!"JPEG".equalsIgnoreCase(formato) && !"PNG".equalsIgnoreCase(formato)) {
                    throw new IllegalArgumentException("Seleccione una imagen JPG o PNG.");
                }
                int ancho = lector.getWidth(0);
                int alto = lector.getHeight(0);
                if ((long) ancho * alto > 32_000_000L) {
                    throw new IllegalArgumentException("La imagen supera los 32 megapíxeles.");
                }
                var opciones = lector.getDefaultReadParam();
                int paso = Math.max(1, Math.max(ancho, alto) / 1200);
                opciones.setSourceSubsampling(paso, paso, 0, 0);
                var original = lector.read(0, opciones);
                double escala = Math.min(1.0, 1200.0 / Math.max(ancho, alto));
                var foto = new BufferedImage(Math.max(1, (int)Math.round(ancho * escala)),
                        Math.max(1, (int)Math.round(alto * escala)), BufferedImage.TYPE_INT_RGB);
                var grafico = foto.createGraphics();
                try {
                    grafico.setColor(Color.WHITE);
                    grafico.fillRect(0, 0, foto.getWidth(), foto.getHeight());
                    grafico.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    grafico.drawImage(original, 0, 0, foto.getWidth(), foto.getHeight(), null);
                } finally {
                    grafico.dispose();
                }
                var salida = new ByteArrayOutputStream();
                ImageIO.write(foto, "jpeg", salida);
                return salida.toByteArray();
            } finally {
                lector.dispose();
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer la imagen. Pruebe con otro archivo JPG o PNG.", e);
        }
    }
}
