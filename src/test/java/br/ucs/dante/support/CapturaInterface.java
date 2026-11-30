package br.ucs.dante.support;

import javafx.scene.Parent;
import javafx.scene.image.WritableImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** Captura somente a cena JavaFX do teste, sem acesso ao restante da área de trabalho. */
public final class CapturaInterface {
    public void salvar(Parent raiz, String nome) throws Exception {
        raiz.applyCss(); raiz.layout();
        WritableImage imagem = raiz.snapshot(null, null);
        int largura = (int) imagem.getWidth();
        int altura = (int) imagem.getHeight();
        ByteArrayOutputStream pixels = new ByteArrayOutputStream();
        try (var comprimido = new DeflaterOutputStream(pixels)) {
            byte[] linha = new byte[largura * 4 + 1];
            for (int y = 0; y < altura; y++) {
                for (int x = 0; x < largura; x++) {
                    int argb = imagem.getPixelReader().getArgb(x, y);
                    int indice = x * 4 + 1;
                    linha[indice] = (byte) (argb >>> 16);
                    linha[indice+1] = (byte) (argb >>> 8);
                    linha[indice+2] = (byte) argb;
                    linha[indice+3] = (byte) (argb >>> 24);
                }
                comprimido.write(linha);
            }
        }
        Path destino = Path.of(System.getProperty("dante.evidenciasInterface", "target/validacao-interface"), nome + ".png");
        Files.createDirectories(destino.getParent());
        try (var arquivo = new DataOutputStream(Files.newOutputStream(destino))) {
            arquivo.writeLong(0x89504e470d0a1a0aL);
            ByteArrayOutputStream cabecalho = new ByteArrayOutputStream();
            try (var dados = new DataOutputStream(cabecalho)) {
                dados.writeInt(largura); dados.writeInt(altura);
                dados.write(new byte[]{8, 6, 0, 0, 0});
            }
            chunk(arquivo, "IHDR", cabecalho.toByteArray());
            chunk(arquivo, "IDAT", pixels.toByteArray());
            chunk(arquivo, "IEND", new byte[0]);
        }
    }

    private void chunk(DataOutputStream arquivo, String tipo, byte[] dados) throws Exception {
        byte[] tipoBytes = tipo.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        CRC32 crc = new CRC32(); crc.update(tipoBytes); crc.update(dados);
        arquivo.writeInt(dados.length); arquivo.write(tipoBytes); arquivo.write(dados);
        arquivo.writeInt((int) crc.getValue());
    }
}
