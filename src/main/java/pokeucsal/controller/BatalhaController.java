package pokeucsal.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import pokeucsal.service.AcaoTurno;
import pokeucsal.service.BatalhaService;
import pokeucsal.service.ConfiguracaoTreinador;
import pokeucsal.service.EstadoBatalha;
import pokeucsal.service.PokemonFactory;

import java.io.IOException;
import java.util.Map;
import java.util.Objects;

/**
 * Controlador REST para sessões de batalha (PvP, humano vs. máquina e máquina vs. máquina).
 */
public class BatalhaController implements HttpHandler {
    public static final String BASE_PATH = "/api/batalhas";

    private final BatalhaService batalhaService;
    private final PayloadMapper payloadMapper;

    public BatalhaController(BatalhaService batalhaService, PokemonFactory pokemonFactory) {
        this.batalhaService = Objects.requireNonNull(batalhaService, "BatalhaService é obrigatório.");
        this.payloadMapper = new PayloadMapper(pokemonFactory);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        HttpSuporte.executarComTratamento(exchange, () -> {
            String sub = HttpSuporte.extrairSubcaminho(exchange, BASE_PATH);
            String metodo = exchange.getRequestMethod();

            if (sub.isEmpty()) {
                tratarRaiz(exchange, metodo);
                return;
            }
            if ("/historico".equals(sub)) {
                if (!"GET".equalsIgnoreCase(metodo)) {
                    HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET");
                    return;
                }
                HttpSuporte.enviarJson(exchange, 200, Map.of("resultados", batalhaService.listarHistoricoResultados()));
                return;
            }

            String[] partes = sub.substring(1).split("/", -1);
            String id = partes[0];
            if (id.isBlank()) {
                HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de batalha não encontrada.");
                return;
            }

            if (partes.length == 1) {
                tratarSessao(exchange, metodo, id);
                return;
            }
            if (partes.length == 2) {
                tratarAcaoSessao(exchange, metodo, id, partes[1]);
                return;
            }

            HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de batalha não encontrada.");
        });
    }

    private void tratarRaiz(HttpExchange exchange, String metodo) throws IOException {
        if (!"POST".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarMetodoNaoPermitido(exchange, "POST");
            return;
        }
        Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
        ConfiguracaoTreinador t1 = payloadMapper.lerConfiguracaoTreinador(JsonCodec.opcionalObjeto(body, "treinador1"));
        ConfiguracaoTreinador t2 = payloadMapper.lerConfiguracaoTreinador(JsonCodec.opcionalObjeto(body, "treinador2"));
        EstadoBatalha estado = batalhaService.iniciarBatalha(t1, t2);
        HttpSuporte.enviarJson(exchange, 201, estado);
    }

    private void tratarSessao(HttpExchange exchange, String metodo, String id) throws IOException {
        if ("GET".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarJson(exchange, 200, batalhaService.consultarEstado(id));
            return;
        }
        if ("DELETE".equalsIgnoreCase(metodo)) {
            batalhaService.encerrarSessao(id);
            HttpSuporte.enviarJson(exchange, 200, Map.of("encerrada", true, "sessaoId", id));
            return;
        }
        HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET, DELETE");
    }

    private void tratarAcaoSessao(HttpExchange exchange, String metodo, String id, String acao) throws IOException {
        switch (acao) {
            case "turnos" -> {
                if (!exigirPost(exchange, metodo)) return;
                Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
                AcaoTurno acaoT1 = payloadMapper.lerAcaoTurno(JsonCodec.opcionalObjeto(body, "acaoT1"));
                AcaoTurno acaoT2 = payloadMapper.lerAcaoTurno(JsonCodec.opcionalObjeto(body, "acaoT2"));
                HttpSuporte.enviarJson(exchange, 200, batalhaService.executarTurno(id, acaoT1, acaoT2));
            }
            case "substituicao" -> {
                if (!exigirPost(exchange, metodo)) return;
                Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
                int numeroTreinador = JsonCodec.exigirInt(body, "numeroTreinador");
                int indicePokemon = JsonCodec.exigirInt(body, "indicePokemon");
                HttpSuporte.enviarJson(exchange, 200,
                        batalhaService.substituirPokemonDesmaiado(id, numeroTreinador, indicePokemon));
            }
            case "simular" -> {
                if (!exigirPost(exchange, metodo)) return;
                HttpSuporte.enviarJson(exchange, 200, batalhaService.simularBatalhaCompleta(id));
            }
            default -> HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de batalha não encontrada.");
        }
    }

    private static boolean exigirPost(HttpExchange exchange, String metodo) throws IOException {
        if (!"POST".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarMetodoNaoPermitido(exchange, "POST");
            return false;
        }
        return true;
    }
}
