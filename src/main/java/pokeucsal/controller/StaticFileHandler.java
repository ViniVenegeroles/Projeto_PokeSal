package pokeucsal.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * Handler leve para servir arquivos estáticos do frontend (HTML, CSS, JS) sem interceptar rotas {@code /api/*}.
 */
public class StaticFileHandler implements HttpHandler {
    private static final Map<String, String> MIME_TYPES = Map.of(
            ".html", "text/html; charset=UTF-8",
            ".css", "text/css; charset=UTF-8",
            ".js", "application/javascript; charset=UTF-8",
            ".json", "application/json; charset=UTF-8",
            ".svg", "image/svg+xml",
            ".png", "image/png"
    );

    private final Path rootDir;

    public StaticFileHandler(Path rootDir) {
        this.rootDir = Objects.requireNonNull(rootDir, "Diretório raiz do frontend é obrigatório.")
                .toAbsolutePath()
                .normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path != null && path.startsWith("/api/")) {
            HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Endpoint da API não encontrado.");
            return;
        }

        String metodo = exchange.getRequestMethod();
        if (!"GET".equalsIgnoreCase(metodo) && !"HEAD".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET");
            return;
        }

        String relativo = (path == null || path.equals("/") || path.isBlank())
                ? "index.html"
                : path.substring(1);

        Path alvo = rootDir.resolve(relativo).normalize();
        if (!alvo.startsWith(rootDir) || !Files.exists(alvo) || Files.isDirectory(alvo)) {
            HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Arquivo estático não encontrado.");
            return;
        }

        byte[] bytes = Files.readAllBytes(alvo);
        exchange.getResponseHeaders().set("Content-Type", resolverMimeType(alvo.getFileName().toString()));
        if ("HEAD".equalsIgnoreCase(metodo)) {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
            return;
        }
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String resolverMimeType(String fileName) {
        int ponto = fileName.lastIndexOf('.');
        if (ponto >= 0) {
            String ext = fileName.substring(ponto).toLowerCase();
            String mime = MIME_TYPES.get(ext);
            if (mime != null) {
                return mime;
            }
        }
        return "application/octet-stream";
    }
}
