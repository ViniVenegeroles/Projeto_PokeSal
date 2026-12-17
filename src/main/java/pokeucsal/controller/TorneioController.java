package pokeucsal.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import pokeucsal.service.AcaoTurno;
import pokeucsal.service.ConfiguracaoTreinador;
import pokeucsal.service.EstadoTorneio;
import pokeucsal.service.PokemonFactory;
import pokeucsal.service.TorneioService;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Controlador REST para criação e orquestração de torneios de 4 ou 8 participantes.
 */
public class TorneioController implements HttpHandler {
    public static final String BASE_PATH = "/api/torneios";
    private static final int TOTAL_PADRAO_PREENCHIMENTO = 4;

    private final TorneioService torneioService;
    private final PayloadMapper payloadMapper;

    public TorneioController(TorneioService torneioService, PokemonFactory pokemonFactory) {
        this.torneioService = Objects.requireNonNull(torneioService, "TorneioService é obrigatório.");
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
            String id = partes[0];
            if (id.isBlank()) {
                HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de torneio não encontrada.");
                return;
            }

            if (partes.length == 1) {
                tratarSessao(exchange, metodo, id);
                return;
            }

            String restante = String.join("/", java.util.Arrays.copyOfRange(partes, 1, partes.length));
            tratarSubrota(exchange, metodo, id, restante);
        });
    }

    private void tratarRaiz(HttpExchange exchange, String metodo) throws IOException {
        if (!"POST".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarMetodoNaoPermitido(exchange, "POST");
            return;
        }
        Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
        List<ConfiguracaoTreinador> participantes = JsonCodec.opcionalListaDeObjetos(body, "participantes")
                .stream()
                .map(payloadMapper::lerConfiguracaoTreinador)
                .toList();
        Integer totalParticipantes = JsonCodec.opcionalInt(body, "totalParticipantes");
        boolean preencherComCpu = JsonCodec.opcionalBoolean(body, "preencherComCpu", false);

        EstadoTorneio criado;
        if (preencherComCpu || (totalParticipantes != null && participantes.size() < totalParticipantes)) {
            int total = totalParticipantes != null ? totalParticipantes : TOTAL_PADRAO_PREENCHIMENTO;
            criado = torneioService.criarTorneioComPreenchimentoCpu(participantes, total);
        } else {
            criado = torneioService.criarTorneio(participantes);
        }
        HttpSuporte.enviarJson(exchange, 201, criado);
    }

    private void tratarSessao(HttpExchange exchange, String metodo, String id) throws IOException {
        if ("GET".equalsIgnoreCase(metodo)) {
            HttpSuporte.enviarJson(exchange, 200, torneioService.consultarEstado(id));
            return;
        }
        if ("DELETE".equalsIgnoreCase(metodo)) {
            torneioService.encerrarSessao(id);
            HttpSuporte.enviarJson(exchange, 200, Map.of("encerrada", true, "sessaoId", id));
            return;
        }
        HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET, DELETE");
    }

    private void tratarSubrota(HttpExchange exchange, String metodo, String id, String subrota) throws IOException {
        switch (subrota) {
            case "confrontos/proximo" -> {
                if (!exigirPost(exchange, metodo)) return;
                HttpSuporte.enviarJson(exchange, 200, torneioService.iniciarProximoConfronto(id));
            }
            case "confrontos/atual/turnos" -> {
                if (!exigirPost(exchange, metodo)) return;
                Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
                AcaoTurno acaoT1 = payloadMapper.lerAcaoTurno(JsonCodec.opcionalObjeto(body, "acaoT1"));
                AcaoTurno acaoT2 = payloadMapper.lerAcaoTurno(JsonCodec.opcionalObjeto(body, "acaoT2"));
                HttpSuporte.enviarJson(exchange, 200, torneioService.executarTurnoConfronto(id, acaoT1, acaoT2));
            }
            case "confrontos/atual/substituicao" -> {
                if (!exigirPost(exchange, metodo)) return;
                Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
                int numeroTreinador = JsonCodec.exigirInt(body, "numeroTreinador");
                int indicePokemon = JsonCodec.exigirInt(body, "indicePokemon");
                HttpSuporte.enviarJson(exchange, 200,
                        torneioService.substituirPokemonConfronto(id, numeroTreinador, indicePokemon));
            }
            case "confrontos/atual/simular" -> {
                if (!exigirPost(exchange, metodo)) return;
                HttpSuporte.enviarJson(exchange, 200, torneioService.simularConfrontoAtual(id));
            }
            case "captura" -> {
                if (!exigirPost(exchange, metodo)) return;
                HttpSuporte.enviarJson(exchange, 200, torneioService.tentarCapturaPosConfronto(id));
            }
            case "participantes/troca" -> {
                if (!exigirPost(exchange, metodo)) return;
                Map<String, Object> body = HttpSuporte.lerJsonObjeto(exchange);
                String nomeTreinador = JsonCodec.exigirString(body, "nomeTreinador");
                int indiceEquipe = JsonCodec.exigirInt(body, "indiceEquipe");
                HttpSuporte.enviarJson(exchange, 200,
                        torneioService.trocarPokemonAtivoParticipante(id, nomeTreinador, indiceEquipe));
            }
            default -> HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de torneio não encontrada.");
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
