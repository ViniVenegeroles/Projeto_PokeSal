package pokeucsal.dto;

/**
 * Retrato imutável das quantidades de itens na mochila.
 */
public record BagResumoDto(
        int pocoes,
        int superPocoes,
        int antidotos,
        int revives,
        int pokebolas
) {
}
