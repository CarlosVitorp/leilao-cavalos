package frontend.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class BackendManager implements AutoCloseable {
    private final ApiClient api;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private Process backendProcess;

    public BackendManager(ApiClient api) {
        this.api = api;
    }

    public CompletableFuture<Void> ensureAvailable() {
        CompletableFuture<Void> result = new CompletableFuture<>();
        api.get("/cavalos").whenComplete((ignored, error) -> {
            if (error == null) {
                result.complete(null);
            } else if (startBackendProcess()) {
                retry(result, 0);
            } else {
                result.completeExceptionally(new IllegalStateException(
                        "Backend offline. Compile backend/src antes de iniciar o frontend."));
            }
        });
        return result;
    }

    private void retry(CompletableFuture<Void> result, int attempt) {
        if (attempt >= 15) {
            result.completeExceptionally(new IllegalStateException(
                    "Não foi possível iniciar o backend na porta 8080."));
            return;
        }
        scheduler.schedule(() -> api.get("/cavalos").whenComplete((ignored, error) -> {
            if (error == null) {
                result.complete(null);
            } else {
                retry(result, attempt + 1);
            }
        }), 300, TimeUnit.MILLISECONDS);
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
        scheduler.shutdownNow();
        if (backendProcess != null && backendProcess.isAlive()) {
            try {
                backendProcess.getOutputStream().close();
            } catch (IOException ignored) { }
            backendProcess.destroy();
        }
    }
}
