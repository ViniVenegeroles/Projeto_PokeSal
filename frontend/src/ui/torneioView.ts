import { batalhaApi } from "../api/batalhaApi.js";
import { torneioApi } from "../api/torneioApi.js";
import { appStore } from "../state/appState.js";
import { EstadoTorneio } from "../types.js";
import { el, executarAcao, limpar, mostrarSucesso } from "./dom.js";

export function renderTorneioView(container: HTMLElement): void {
    limpar(container);
    const state = appStore.getState();
    const torneio = state.torneio;

    if (!torneio) {
        const vazio = el("div", "card");
        vazio.appendChild(el("h2", undefined, "Painel do Torneio"));
        vazio.appendChild(el("p", "muted", "Nenhum torneio ativo. Crie um torneio de 4 ou 8 participantes no Menu."));
        container.appendChild(vazio);
        return;
    }

    const wrapper = el("div", "stack");

    // Cabeçalho do Torneio
    const cardHeader = el("div", "card stack");
    const rowTopo = el("div", "arena-header");
    const tituloBox = el("div");
    tituloBox.appendChild(el("h2", undefined, `Torneio — Fase: ${torneio.faseAtual}`));
    tituloBox.appendChild(
        el(
            "div",
            "muted",
            torneio.finalizado
                ? `Campeão: ${torneio.campeao ?? "-"}`
                : `Confronto ${torneio.confrontoAtualIndex + 1} de ${torneio.totalConfrontosNaFase}`
        )
    );
    rowTopo.appendChild(tituloBox);

    const acoes = el("div", "row");
    const batalhaEmAndamento =
        torneio.batalhaAtualId !== null &&
        state.batalha !== null &&
        state.batalha.sessaoId === torneio.batalhaAtualId &&
        !state.batalha.finalizada;

    if (!torneio.finalizado && !batalhaEmAndamento) {
        const btnProximo = el("button", "btn btn-primary", "Iniciar Próximo Confronto");
        btnProximo.type = "button";
        btnProximo.disabled = state.carregando;
        btnProximo.addEventListener("click", () => {
            void iniciarConfrontoAtual(torneio);
        });
        acoes.appendChild(btnProximo);
    }

    if (batalhaEmAndamento && torneio.batalhaAtualId) {
        const btnIrArena = el("button", "btn btn-primary", "Abrir Arena do Confronto");
        btnIrArena.type = "button";
        btnIrArena.addEventListener("click", () => {
            appStore.setState({ tela: "arena" });
        });
        acoes.appendChild(btnIrArena);

        const btnSimular = el("button", "btn btn-secondary", "Simular Confronto (CPU)");
        btnSimular.type = "button";
        btnSimular.disabled = state.carregando;
        btnSimular.addEventListener("click", () => {
            void executarAcao(async () => {
                const atualizado = await torneioApi.simularConfrontoAtual(torneio.sessaoId);
                const batalhaAtual = torneio.batalhaAtualId
                    ? await batalhaApi.consultar(torneio.batalhaAtualId)
                    : null;
                appStore.setState({
                    torneio: atualizado,
                    batalha: batalhaAtual,
                    logTorneio: [...state.logTorneio, ...atualizado.eventos]
                });
            });
        });
        acoes.appendChild(btnSimular);
    }

    if (torneio.podeTentarCaptura) {
        const btnCaptura = el("button", "btn btn-success", "Tentar Capturar Pokésal Derrotado");
        btnCaptura.type = "button";
        btnCaptura.disabled = state.carregando;
        btnCaptura.addEventListener("click", () => {
            void executarAcao(async () => {
                const res = await torneioApi.tentarCapturaPosConfronto(torneio.sessaoId);
                const atualizado = await torneioApi.consultar(torneio.sessaoId);
                appStore.setState({
                    torneio: atualizado,
                    ultimaCaptura: res
                });
                mostrarSucesso(res.mensagem);
            });
        });
        acoes.appendChild(btnCaptura);
    }

    const btnEncerrar = el("button", "btn btn-danger", "Encerrar Torneio");
    btnEncerrar.type = "button";
    btnEncerrar.disabled = state.carregando;
    btnEncerrar.addEventListener("click", () => {
        void executarAcao(async () => {
            await torneioApi.encerrar(torneio.sessaoId);
            appStore.setState({
                torneio: null,
                batalha: null,
                batalhaEmTorneio: false,
                tela: "menu"
            });
            mostrarSucesso("Sessão de torneio encerrada.");
        });
    });
    acoes.appendChild(btnEncerrar);

    rowTopo.appendChild(acoes);
    cardHeader.appendChild(rowTopo);

    if (torneio.finalizado && torneio.campeao) {
        const bannerCampeao = el("div", "banner banner-success");
        bannerCampeao.textContent = `Torneio encerrado! Campeão: ${torneio.campeao}.`;
        cardHeader.appendChild(bannerCampeao);
    }

    if (state.ultimaCaptura) {
        const capInfo = el(
            "div",
            `banner ${state.ultimaCaptura.sucesso ? "banner-success" : ""}`
        );
        capInfo.textContent = `Captura: ${state.ultimaCaptura.mensagem}`;
        cardHeader.appendChild(capInfo);
    }

    wrapper.appendChild(cardHeader);

    // Chave da fase + Participantes
    const grid = el("div", "grid-2");

    const cardChave = el("div", "card stack");
    cardChave.appendChild(el("h3", undefined, "Confrontos da Fase"));
    if (torneio.confrontosNaFase.length === 0) {
        cardChave.appendChild(el("div", "muted", "Todos os confrontos foram concluídos."));
    } else {
        for (const c of torneio.confrontosNaFase) {
            const atual = c.indice === torneio.confrontoAtualIndex;
            const item = el("div", `match-card ${atual ? "match-current" : ""}`);
            item.appendChild(el("strong", undefined, `#${c.indice + 1}: ${c.treinador1} vs ${c.treinador2}`));
            item.appendChild(
                el(
                    "span",
                    `badge ${c.concluido ? "badge-ok" : ""}`,
                    c.concluido ? "Concluído" : atual ? "Atual" : "Pendente"
                )
            );
            cardChave.appendChild(item);
        }
    }
    grid.appendChild(cardChave);

    const cardLog = el("div", "card stack");
    cardLog.appendChild(el("h3", undefined, "Eventos do Torneio"));
    const logBox = el("div", "event-log");
    for (const ev of state.logTorneio) {
        const item = el("div", "event-item");
        item.appendChild(el("span", "event-tag", `[${ev.tipo}]`));
        item.appendChild(el("span", undefined, ev.mensagem));
        logBox.appendChild(item);
    }
    cardLog.appendChild(logBox);
    grid.appendChild(cardLog);

    wrapper.appendChild(grid);

    // Tabela de Participantes e Troca de Titular entre confrontos
    const cardParticipantes = el("div", "card stack");
    cardParticipantes.appendChild(el("h3", undefined, "Participantes e Equipes"));
    const wrapTabela = el("div", "table-wrap");
    const table = el("table", "standings");
    const thead = el("thead");
    const trHead = el("tr");
    for (const col of ["Treinador", "Tipo", "Vitórias", "Situação", "Titular", "Equipe / Ação"]) {
        trHead.appendChild(el("th", undefined, col));
    }
    thead.appendChild(trHead);
    table.appendChild(thead);

    const tbody = el("tbody");
    for (const p of torneio.participantes) {
        const tr = el("tr");
        tr.appendChild(el("td", undefined, p.nome));
        tr.appendChild(el("td", undefined, p.cpu ? "CPU" : "Humano"));
        tr.appendChild(el("td", undefined, String(p.vitorias)));
        tr.appendChild(el("td", undefined, p.situacao || "Em disputa"));
        tr.appendChild(el("td", undefined, `${p.pokemonAtivo.nome} (${p.pokemonAtivo.tipo})`));

        const tdEquipe = el("td");
        if (!p.cpu && p.equipe.length > 1 && !batalhaEmAndamento) {
            const rowTroca = el("div", "row");
            const select = el("select");
            p.equipe.forEach((pk, idx) => {
                const opt = el("option", undefined, `${pk.nome} (${pk.tipo})`);
                opt.value = String(idx);
                if (pk.nome === p.pokemonAtivo.nome) {
                    opt.selected = true;
                }
                select.appendChild(opt);
            });
            const btnTrocar = el("button", "btn btn-secondary", "Definir Titular");
            btnTrocar.type = "button";
            btnTrocar.disabled = state.carregando;
            btnTrocar.addEventListener("click", () => {
                void executarAcao(async () => {
                    const atualizado = await torneioApi.trocarTitular(
                        torneio.sessaoId,
                        p.nome,
                        Number(select.value)
                    );
                    appStore.setState({
                        torneio: atualizado,
                        logTorneio: [...state.logTorneio, ...atualizado.eventos]
                    });
                });
            });
            rowTroca.appendChild(select);
            rowTroca.appendChild(btnTrocar);
            tdEquipe.appendChild(rowTroca);
        } else {
            tdEquipe.textContent = p.equipe.map((pk) => pk.nome).join(", ");
        }
        tr.appendChild(tdEquipe);
        tbody.appendChild(tr);
    }
    table.appendChild(tbody);
    wrapTabela.appendChild(table);
    cardParticipantes.appendChild(wrapTabela);
    wrapper.appendChild(cardParticipantes);

    container.appendChild(wrapper);
}

async function iniciarConfrontoAtual(torneio: EstadoTorneio): Promise<void> {
    await executarAcao(async () => {
        const state = appStore.getState();
        const atualizado = await torneioApi.iniciarProximoConfronto(torneio.sessaoId);
        if (!atualizado.batalhaAtualId) {
            throw new Error("O servidor não retornou o ID da batalha iniciada.");
        }
        const batalha = await batalhaApi.consultar(atualizado.batalhaAtualId);
        appStore.setState({
            torneio: atualizado,
            batalha,
            batalhaEmTorneio: true,
            acaoPendenteT1: null,
            acaoPendenteT2: null,
            ultimaCaptura: null,
            logBatalha: [...batalha.eventos],
            logTorneio: [...state.logTorneio, ...atualizado.eventos],
            tela: "arena"
        });
    });
}
