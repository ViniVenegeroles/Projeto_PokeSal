import { requestJson } from "./httpClient.js";
export const batalhaApi = {
    iniciar(treinador1, treinador2) {
        return requestJson("/api/batalhas", {
            method: "POST",
            body: JSON.stringify({ treinador1, treinador2 })
        });
    },
    consultar(id) {
        return requestJson(`/api/batalhas/${encodeURIComponent(id)}`);
    },
    executarTurno(id, acaoT1, acaoT2) {
        return requestJson(`/api/batalhas/${encodeURIComponent(id)}/turnos`, {
            method: "POST",
            body: JSON.stringify({ acaoT1, acaoT2 })
        });
    },
    substituirPokemon(id, numeroTreinador, indicePokemon) {
        return requestJson(`/api/batalhas/${encodeURIComponent(id)}/substituicao`, {
            method: "POST",
            body: JSON.stringify({ numeroTreinador, indicePokemon })
        });
    },
    simularCompleta(id) {
        return requestJson(`/api/batalhas/${encodeURIComponent(id)}/simular`, { method: "POST" });
    },
    async listarHistorico() {
        const res = await requestJson("/api/batalhas/historico");
        return res.resultados;
    },
    encerrar(id) {
        return requestJson(`/api/batalhas/${encodeURIComponent(id)}`, { method: "DELETE" });
    }
};
