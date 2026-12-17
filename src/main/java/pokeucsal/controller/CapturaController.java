package pokeucsal.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import pokeucsal.model.Pokemon;
import pokeucsal.model.Treinador;
import pokeucsal.service.CapturaService;
import pokeucsal.service.ConfiguracaoTreinador;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.ResultadoCaptura;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Controlador REST para tentativas de captura e consulta de capturas por treinador.
 */
public class CapturaController implements HttpHandler {
    public static final String BASE_PATH = "/api/capturas";

    private final CapturaService capturaService;
    private final PokemonFactory pokemonFactory;
    private final PayloadMapper payloadMapper;

    public CapturaController(CapturaService capturaService, PokemonFactory pokemonFactory) {
        this.capturaService = Objects.requireNonNull(capturaService, "CapturaService é obrigatório.");
        this.pokemonFactory = Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");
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

            String[] partes = sub.substring(1).split("/", -1);
            if (partes.length == 1 && !partes[0].isBlank()) {
                if (!"GET".equalsIgnoreCase(metodo)) {
                    HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET");
                    return;
                }
                enviarCapturas(exchange, partes[0]);
                return;
            }

            HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de captura não encontrada.");
        });
    }

    private void tratarRaiz(HttpExchange exchange, String metodo) throws IOException {
        if ("GET".equalsIgnoreCase(metodo)) {
            String treinador = HttpSuporte.extrairQueryParams(exchange).get("treinador");
            if (treinador == null || treinador.isBlank()) {
                throw new IllegalArgumentException("Parâmetro 'treinador' é obrigatório.");
            }
            enviarCapturas(exchange, treinador);
            return;
        }
        if ("POST".equalsIgnoreCase(metodo)) {
            Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
            ConfiguracaoTreinador cfg = payloadMapper.lerConfiguracaoTreinador(
                    JsonCodec.opcionalObjeto(body, "treinador")
            );
            Treinador treinador = pokemonFactory.criarTreinador(cfg);
            Pokemon alvo = resolverAlvo(body);
            ResultadoCaptura resultado = capturaService.tentarCaptura(treinador, alvo);
            HttpSuporte.enviarJson(exchange, 200, resultado);
            return;
        }
        HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET, POST");
    }

    private Pokemon resolverAlvo(Map<String, Object> body) {
        Integer numeroAlvo = JsonCodec.opcionalInt(body, "numeroPokemonAlvo");
        if (numeroAlvo != null) {
            return pokemonFactory.criarPokemon(numeroAlvo);
        }
        String nomeAlvo = JsonCodec.opcionalString(body, "nomePokemonAlvo");
        if (nomeAlvo != null && !nomeAlvo.isBlank()) {
            return pokemonFactory.criarPokemonPorNome(nomeAlvo);
        }
        throw new IllegalArgumentException("Informe 'numeroPokemonAlvo' ou 'nomePokemonAlvo'.");
    }

    private void enviarCapturas(HttpExchange exchange, String treinador) throws IOException {
        List<String> capturas = capturaService.listarCapturasPorTreinador(treinador);
        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("treinador", treinador);
        resposta.put("capturas", capturas);
        HttpSuporte.enviarJson(exchange, 200, resposta);
    }
}
