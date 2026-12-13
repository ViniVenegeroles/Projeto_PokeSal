package pokeucsal.repository;

import pokeucsal.model.Batalha;
import pokeucsal.model.Torneio;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Armazenamento em memória de sessões ativas de batalha e torneio,
 * sem lógica de orquestração de turnos ou chaves.
 */
public class RepositorioSessoesMemoria {
    private final Map<String, Batalha> batalhas = new ConcurrentHashMap<>();
    private final Map<String, Torneio> torneios = new ConcurrentHashMap<>();

    public void salvarBatalha(String id, Batalha batalha) {
        if (id != null && batalha != null) {
            batalhas.put(id, batalha);
        }
    }

    public Optional<Batalha> buscarBatalha(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(batalhas.get(id));
    }

    public void removerBatalha(String id) {
        if (id != null) {
            batalhas.remove(id);
        }
    }

    public void salvarTorneio(String id, Torneio torneio) {
        if (id != null && torneio != null) {
            torneios.put(id, torneio);
        }
    }

    public Optional<Torneio> buscarTorneio(String id) {
        return id == null ? Optional.empty() : Optional.ofNullable(torneios.get(id));
    }

    public void removerTorneio(String id) {
        if (id != null) {
            torneios.remove(id);
        }
    }
}
