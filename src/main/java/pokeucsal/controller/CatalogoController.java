package pokeucsal.controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import pokeucsal.dto.PokemonStatusDto;
import pokeucsal.service.ClimaTerrenoService;
import pokeucsal.service.PokemonFactory;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Controlador REST para consulta do catálogo de Pokémon e terrenos disponíveis.
 */
public class CatalogoController implements HttpHandler {
    public static final String BASE_PATH = "/api/catalogo";

    private final PokemonFactory pokemonFactory;
    private final ClimaTerrenoService climaTerrenoService;

    public CatalogoController(PokemonFactory pokemonFactory, ClimaTerrenoService climaTerrenoService) {
        this.pokemonFactory = Objects.requireNonNull(pokemonFactory, "PokemonFactory é obrigatório.");
        this.climaTerrenoService = Objects.requireNonNull(climaTerrenoService, "ClimaTerrenoService é obrigatório.");
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        HttpSuporte.executarComTratamento(exchange, () -> {
            String sub = HttpSuporte.extrairSubcaminho(exchange, BASE_PATH);
            String metodo = exchange.getRequestMethod();

            switch (sub) {
                case "/pokemons" -> {
                    if (!"GET".equalsIgnoreCase(metodo)) {
                        HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET");
                        return;
                    }
                    HttpSuporte.enviarJson(exchange, 200, listarPokemons());
                }
                case "/terrenos" -> {
                    if (!"GET".equalsIgnoreCase(metodo)) {
                        HttpSuporte.enviarMetodoNaoPermitido(exchange, "GET");
                        return;
                    }
                    HttpSuporte.enviarJson(exchange, 200, listarTerrenos());
                }
                default -> HttpSuporte.enviarErro(exchange, 404, "NaoEncontrado", "Rota de catálogo não encontrada.");
            }
        });
    }

    private Map<String, Object> listarPokemons() {
        List<PokemonStatusDto> lista = pokemonFactory.listarCatalogo();
        List<Map<String, Object>> itens = new ArrayList<>(lista.size());
        for (int i = 0; i < lista.size(); i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("numero", i + 1);
            item.put("pokemon", lista.get(i));
            itens.add(item);
        }
        return Map.of("pokemons", itens);
    }

    private Map<String, Object> listarTerrenos() {
        String terrenoAtual = climaTerrenoService.obterTerrenoAtual();
        List<String> disponiveis = climaTerrenoService.listarTerrenosDisponiveis(null);
        List<Map<String, Object>> detalhados = new ArrayList<>(disponiveis.size());
        for (String nome : disponiveis) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("nome", nome);
            item.put("efeito", climaTerrenoService.descreverEfeito(nome));
            detalhados.add(item);
        }

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("terrenoAtual", terrenoAtual);
        resposta.put("efeitoAtual", climaTerrenoService.descreverEfeito(terrenoAtual));
        resposta.put("dia", climaTerrenoService.ehDia(null));
        resposta.put("disponiveis", detalhados);
        return resposta;
    }
}
