package br.ucs.dante.support;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.util.Duration;

/** Grava opcionalmente apenas a janela de revisão do teste, em Windows. */
public final class GravacaoRevisao implements AutoCloseable {
    private Process processo;

    public GravacaoRevisao(String titulo) throws Exception {
        String ffmpeg = System.getProperty("dante.ffmpeg");
        if (ffmpeg == null || ffmpeg.isBlank()) { return; }
        Path destino = Path.of(System.getProperty("dante.evidenciasInterface", "target/validacao-interface"));
        Files.createDirectories(destino);
        processo = new ProcessBuilder(ffmpeg, "-hide_banner", "-y",
            "-f", "gdigrab", "-framerate", "10", "-draw_mouse", "0",
            "-i", "title=" + titulo, "-vf", "pad=ceil(iw/2)*2:ceil(ih/2)*2",
            "-c:v", "libx264", "-preset", "ultrafast", "-crf", "22",
            "-pix_fmt", "yuv420p", destino.resolve("revisao-interface.mp4").toString())
            .redirectErrorStream(true).redirectOutput(destino.resolve("ffmpeg.log").toFile()).start();
        pausar(1);
        if (!processo.isAlive()) {
            throw new IllegalStateException("A gravação não iniciou. Confira " + destino.resolve("ffmpeg.log") + ".");
        }
    }

    public void pausar(double segundos) {
        if (processo == null) { return; }
        Object chave = new Object();
        PauseTransition pausa = new PauseTransition(Duration.seconds(segundos));
        pausa.setOnFinished(evento -> Platform.exitNestedEventLoop(chave, null));
        pausa.play();
        Platform.enterNestedEventLoop(chave);
    }

    @Override public void close() throws Exception {
        if (processo == null) { return; }
        if (processo.isAlive()) {
            processo.getOutputStream().write("q\n".getBytes(StandardCharsets.US_ASCII));
            processo.getOutputStream().flush();
            processo.getOutputStream().close();
        }
        if (!processo.waitFor(15, TimeUnit.SECONDS)) {
            processo.destroyForcibly();
            throw new IllegalStateException("FFmpeg não concluiu a gravação.");
        }
        if (processo.exitValue() != 0) { throw new IllegalStateException("FFmpeg falhou ao concluir a gravação."); }
    }
}
