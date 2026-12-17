import { requestJson } from "./httpClient.js";
export const catalogoApi = {
    async listarPokemons() {
        const resposta = await requestJson("/api/catalogo/pokemons");
        return resposta.pokemons;
    },
    async listarTerrenos() {
        return requestJson("/api/catalogo/terrenos");
    }
};
