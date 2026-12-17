package pokeucsal.repository;

import java.util.*;

/**
 * Implementação em memória de {@link RepositorioCapturas}.
 */
public class RepositorioCapturasMemoria implements RepositorioCapturas {
    private final Map<String, List<String>> capturasPorTreinador = new LinkedHashMap<>();

    @Override
    public void salvarCaptura(String treinador, String pokemonCapturado) {
        if (treinador == null || pokemonCapturado == null) return;
        capturasPorTreinador
                .computeIfAbsent(treinador, k -> new ArrayList<>())
                .add(pokemonCapturado);
    }

    public List<String> listarPorTreinador(String treinador) {
        return Collections.unmodifiableList(
                capturasPorTreinador.getOrDefault(treinador, List.of())
        );
    }
}
