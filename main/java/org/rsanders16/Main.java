package org.rsanders16;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class Main {

    private static final Logger LOGGER = LogManager.getLogger(Main.class);

    static void main(final String[] args) {
        final String[] argsSanatized;

        if (args == null || args.length == 0 || args[0].isBlank()) {
            argsSanatized = new String[]{"echo"};
        } else {
            argsSanatized = args;
        }

        final ProcessBuilder processBuilder = new ProcessBuilder(argsSanatized);

        try (final Process process = processBuilder.start()) {
            final CompletableFuture<Process> processExitFuture = process.onExit();
            try {
                final Process x = processExitFuture.get();
                assert !x.isAlive();
                assert 0 == x.exitValue();

                try (final InputStream stdout = x.getInputStream();
                     final InputStream stderr = x.getErrorStream()) {
                    final byte[] stdoutBytes = stdout.readAllBytes();
                    final byte[] stderrBytes = stderr.readAllBytes();

                    final String stdoutString = new String(stdoutBytes, StandardCharsets.UTF_8).strip();
                    final String stderrString = new String(stderrBytes, StandardCharsets.UTF_8).strip();

                    LOGGER.info(stdoutString);
                    LOGGER.error(stderrString);
                }
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            } catch (final ExecutionException e) {
                throw new IllegalStateException(e);
            }
        } catch (final IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
