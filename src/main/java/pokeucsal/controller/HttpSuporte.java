package pokeucsal.controller;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Utilitário HTTP compartilhado pelos controladores para CORS, leitura de corpo,
 * serialização JSON e tratamento uniforme de exceções.
 */
public final class HttpSuporte {
    private static final Logger LOG = Logger.getLogger(HttpSuporte.class.getName());
    private static final String CONTENT_TYPE_JSON = "application/json; charset=UTF-8";

    private HttpSuporte() {
    }

    @FunctionalInterface
    public interface AcaoHttp {
        void executar() throws IOException;
    }

    public static void executarComTratamento(HttpExchange exchange, AcaoHttp acao) throws IOException {
        aplicarCors(exchange.getResponseHeaders());
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }
        try {
            acao.executar();
        } catch (IllegalArgumentException | IllegalStateException e) {
            enviarErro(exchange, 400, "RequisicaoInvalida", e.getMessage());
        } catch (NoSuchElementException e) {
            enviarErro(exchange, 404, "NaoEncontrado", e.getMessage());
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Erro interno ao processar requisição HTTP", e);
            enviarErro(exchange, 500, "ErroInterno", "Erro interno ao processar a requisição.");
        }
    }

    public static void aplicarCors(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, Accept");
    }

    public static String lerCorpoUtf8(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    public static Map<String, Object> lerJsonObjeto(HttpExchange exchange) throws IOException {
        return JsonCodec.parseObject(lerCorpoUtf8(exchange));
    }

    public static void enviarJson(HttpExchange exchange, int status, Object payload) throws IOException {
        byte[] bytes = JsonCodec.toJson(payload).getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        aplicarCors(headers);
        headers.set("Content-Type", CONTENT_TYPE_JSON);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void enviarErro(HttpExchange exchange, int status, String erro, String mensagem) throws IOException {
        String msgSegura = (mensagem == null || mensagem.isBlank()) ? erro : mensagem;
        enviarJson(exchange, status, new ErroApi(status, erro, msgSegura));
    }

    public static void enviarMetodoNaoPermitido(HttpExchange exchange, String metodoPermitido) throws IOException {
        exchange.getResponseHeaders().set("Allow", metodoPermitido);
        enviarErro(
                exchange,
                405,
                "MetodoNaoPermitido",
                "Método " + exchange.getRequestMethod() + " não permitido. Use: " + metodoPermitido + "."
        );
    }

    public static String extrairSubcaminho(HttpExchange exchange, String basePath) {
        String path = exchange.getRequestURI().getPath();
        if (path == null || !path.startsWith(basePath)) {
            return "";
        }
        String sub = path.substring(basePath.length());
        while (sub.endsWith("/") && sub.length() > 1) {
            sub = sub.substring(0, sub.length() - 1);
        }
        return "/".equals(sub) ? "" : sub;
    }

    public static Map<String, String> extrairQueryParams(HttpExchange exchange) {
        String rawQuery = exchange.getRequestURI().getRawQuery();
        Map<String, String> params = new LinkedHashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return params;
        }
        for (String par : rawQuery.split("&")) {
            int idx = par.indexOf('=');
            if (idx > 0) {
                String chave = URLDecoder.decode(par.substring(0, idx), StandardCharsets.UTF_8);
                String valor = URLDecoder.decode(par.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(chave, valor);
            }
        }
        return params;
    }
}
