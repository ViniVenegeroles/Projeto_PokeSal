import { requestJson } from "./httpClient.js";
export const capturaApi = {
    tentarCaptura(treinador, numeroPokemonAlvo) {
        return requestJson("/api/capturas", {
            method: "POST",
            body: JSON.stringify({ treinador, numeroPokemonAlvo })
        });
    },
    listarPorTreinador(treinador) {
        return requestJson(`/api/capturas/${encodeURIComponent(treinador)}`);
    }
};
