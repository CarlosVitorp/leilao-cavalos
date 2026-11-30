package frontend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class BackendManager implements AutoCloseable {
    private final ApiClient api;
    private Process backendProcess;

    public BackendManager(ApiClient api) {
        this.api = api;
    }

    public void ensureAvailable() {
        try {
            api.get("/cavalos");
            return;
        } catch (ApiClient.ApiException ignored) { }

        if (!startBackendProcess()) {
            throw new IllegalStateException("Backend offline. Compile backend/src antes de iniciar o frontend.");
        }
        for (int attempt = 0; attempt < 15; attempt++) {
            try {
                Thread.sleep(300);
                api.get("/cavalos");
                return;
            } catch (ApiClient.ApiException ignored) {
                // O servidor ainda está iniciando.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Inicialização do backend interrompida.", e);
            }
        }
        throw new IllegalStateException("Não foi possível iniciar o backend na porta 8080.");
    }

    private boolean startBackendProcess() {
        Path backendOut = Paths.get("..", "backend", "out").toAbsolutePath().normalize();
        if (!Files.exists(backendOut.resolve("Main.class"))) {
            backendOut = Paths.get("backend", "out").toAbsolutePath().normalize();
        }
        if (!Files.exists(backendOut.resolve("Main.class"))) return false;

        String javaExecutable = Paths.get(System.getProperty("java.home"), "bin", "java.exe").toString();
        try {
            backendProcess = new ProcessBuilder(javaExecutable, "-cp", backendOut.toString(), "Main")
                    .directory(backendOut.toFile())
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    @Override
    public void close() {
        if (backendProcess != null && backendProcess.isAlive()) {
            try {
                backendProcess.getOutputStream().close();
            } catch (IOException ignored) { }
            backendProcess.destroy();
        }
    }
}
