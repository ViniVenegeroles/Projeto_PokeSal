package pokeucsal.repository;

import pokeucsal.model.ResultadoBatalha;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Implementação em memória de {@link RepositorioResultados}.
 */
public class RepositorioResultadosMemoria implements RepositorioResultados {
    private final List<ResultadoBatalha> resultados = new ArrayList<>();

    @Override
    public void salvarResultado(ResultadoBatalha resultado) {
        if (resultado != null) {
            resultados.add(resultado);
        }
    }

    public List<ResultadoBatalha> listarTodos() {
        return Collections.unmodifiableList(resultados);
    }
}
