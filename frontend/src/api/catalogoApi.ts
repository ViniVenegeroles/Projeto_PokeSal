import { CatalogoPokemonItem, TerrenosResposta } from "../types.js";
import { requestJson } from "./httpClient.js";

export const catalogoApi = {
    async listarPokemons(): Promise<CatalogoPokemonItem[]> {
        const resposta = await requestJson<{ pokemons: CatalogoPokemonItem[] }>(
            "/api/catalogo/pokemons"
        );
        return resposta.pokemons;
    },

    async listarTerrenos(): Promise<TerrenosResposta> {
        return requestJson<TerrenosResposta>("/api/catalogo/terrenos");
    }
};
