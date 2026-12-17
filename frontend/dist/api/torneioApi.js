import { requestJson } from "./httpClient.js";
export const torneioApi = {
    criar(participantes, totalParticipantes, preencherComCpu) {
        return requestJson("/api/torneios", {
            method: "POST",
            body: JSON.stringify({
                participantes,
                totalParticipantes,
                preencherComCpu
            })
        });
    },
    consultar(id) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}`);
    },
    iniciarProximoConfronto(id) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/confrontos/proximo`, { method: "POST" });
    },
    executarTurnoConfronto(id, acaoT1, acaoT2) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/confrontos/atual/turnos`, {
            method: "POST",
            body: JSON.stringify({ acaoT1, acaoT2 })
        });
    },
    substituirPokemonConfronto(id, numeroTreinador, indicePokemon) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/confrontos/atual/substituicao`, {
            method: "POST",
            body: JSON.stringify({ numeroTreinador, indicePokemon })
        });
    },
    simularConfrontoAtual(id) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/confrontos/atual/simular`, { method: "POST" });
    },
    tentarCapturaPosConfronto(id) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/captura`, { method: "POST" });
    },
    trocarTitular(id, nomeTreinador, indiceEquipe) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}/participantes/troca`, {
            method: "POST",
            body: JSON.stringify({ nomeTreinador, indiceEquipe })
        });
    },
    encerrar(id) {
        return requestJson(`/api/torneios/${encodeURIComponent(id)}`, { method: "DELETE" });
    }
};
