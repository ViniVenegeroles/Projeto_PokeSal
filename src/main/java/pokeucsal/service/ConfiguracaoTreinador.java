package pokeucsal.service;

/**
 * Configuração de entrada para criação de um treinador (humano ou máquina).
 */
public record ConfiguracaoTreinador(String nome, int numeroPokemon, boolean cpu) {
    public ConfiguracaoTreinador {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Nome do treinador é obrigatório.");
        }
    }
}
