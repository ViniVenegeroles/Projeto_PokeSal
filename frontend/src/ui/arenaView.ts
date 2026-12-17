import { batalhaApi } from "../api/batalhaApi.js";
import { torneioApi } from "../api/torneioApi.js";
import { appStore } from "../state/appState.js";
import {
    AcaoTurnoPayload,
    EstadoBatalha,
    ItemTipoCodigo,
    TreinadorEstado
} from "../types.js";
import {
    criarBadgeStatus,
    criarBadgeTipo,
    el,
    executarAcao,
    limpar,
    mostrarSucesso
} from "./dom.js";

export function renderArenaView(container: HTMLElement): void {
    limpar(container);
    const state = appStore.getState();
    const batalha = state.batalha;

    if (!batalha) {
        const vazio = el("div", "card");
        vazio.appendChild(el("h2", undefined, "Arena de Batalha"));
        vazio.appendChild(el("p", "muted", "Nenhuma batalha ativa no momento. Inicie uma no Menu."));
        container.appendChild(vazio);
        return;
    }

    const wrapper = el("div", "stack");

    // Cabeçalho da arena
    const cardArena = el("div", "card stack");
    const header = el("div", "arena-header");
    const infoTopo = el("div");
    infoTopo.appendChild(
        el("h2", undefined, `Arena - Turno ${batalha.turnoAtual}${batalha.finalizada ? " (Encerrada)" : ""}`)
    );
    infoTopo.appendChild(
        el("div", "muted", `Terreno: ${batalha.terrenoAtual} — ${batalha.efeitoTerreno}`)
    );
    header.appendChild(infoTopo);

    const acoesTopo = el("div", "row");
    if (state.batalhaEmTorneio && state.torneio) {
        const btnTorneio = el("button", "btn btn-primary", "Voltar ao Painel do Torneio");
        btnTorneio.type = "button";
        btnTorneio.addEventListener("click", () => {
            void executarAcao(async () => {
                if (state.torneio) {
                    const torneioAtualizado = await torneioApi.consultar(state.torneio.sessaoId);
                    appStore.setState({ torneio: torneioAtualizado, tela: "torneio" });
                }
            });
        });
        acoesTopo.appendChild(btnTorneio);
    } else if (!batalha.finalizada) {
        const btnEncerrar = el("button", "btn btn-danger", "Encerrar Sessão");
        btnEncerrar.type = "button";
        btnEncerrar.disabled = state.carregando;
        btnEncerrar.addEventListener("click", () => {
            void executarAcao(async () => {
                await batalhaApi.encerrar(batalha.sessaoId);
                appStore.setState({
                    batalha: null,
                    acaoPendenteT1: null,
                    acaoPendenteT2: null,
                    tela: "menu"
                });
                mostrarSucesso("Sessão de batalha encerrada.");
            });
        });
        acoesTopo.appendChild(btnEncerrar);
    }
    header.appendChild(acoesTopo);
    cardArena.appendChild(header);

    if (batalha.ultimoResultadoAcao && !batalha.ultimoResultadoAcao.sucesso) {
        const aviso = el("div", "banner banner-error");
        aviso.textContent = batalha.ultimoResultadoAcao.mensagem;
        cardArena.appendChild(aviso);
    }

    if (batalha.finalizada && batalha.resultadoFinal) {
        const r = batalha.resultadoFinal;
        const resumo = el("div", "banner banner-success");
        resumo.textContent =
            `Vencedor: ${r.vencedor} (${r.pokemonVencedor}) derrotou ${r.perdedor} (${r.pokemonPerdedor}) em ${r.turnos} turno(s).`;
        cardArena.appendChild(resumo);
    }

    // Cards dos dois treinadores
    const grid = el("div", "grid-2");
    grid.appendChild(criarCardTreinadorArena(batalha, 1, batalha.treinador1));
    grid.appendChild(criarCardTreinadorArena(batalha, 2, batalha.treinador2));
    cardArena.appendChild(grid);

    // Controles para PvP (2 humanos) ou CPU vs CPU
    if (!batalha.finalizada && !batalha.aguardandoTrocaT1 && !batalha.aguardandoTrocaT2) {
        cardArena.appendChild(criarBarraExecucaoTurno(batalha));
    }

    wrapper.appendChild(cardArena);

    // Log de eventos e histórico
    wrapper.appendChild(criarCardLogEHistorico(batalha));

    container.appendChild(wrapper);
}

function criarCardTreinadorArena(
    batalha: EstadoBatalha,
    numeroTreinador: 1 | 2,
    t: TreinadorEstado
): HTMLElement {
    const state = appStore.getState();
    const card = el("div", "card-alt stack");
    const p = t.pokemonAtivo;

    const topo = el("div", "row");
    topo.appendChild(el("h3", undefined, `${t.nome} (${t.cpu ? "CPU" : "Humano"})`));
    topo.appendChild(criarBadgeTipo(p.tipo));
    topo.appendChild(criarBadgeStatus(p.status));
    card.appendChild(topo);

    // HP Bar
    const pct = p.maxHp > 0 ? Math.max(0, Math.min(100, Math.round((p.hp / p.maxHp) * 100))) : 0;
    const hpInfo = el("div");
    hpInfo.appendChild(el("strong", undefined, `${p.nome} — HP ${p.hp} / ${p.maxHp} (${pct}%)`));
    const track = el("div", "hp-track");
    const fill = el("div", `hp-fill ${pct <= 25 ? "hp-low" : pct <= 55 ? "hp-mid" : ""}`);
    fill.style.width = `${pct}%`;
    track.appendChild(fill);
    hpInfo.appendChild(track);
    hpInfo.appendChild(el("div", "stat-line", `ATK ${p.atk} | DEF ${p.def} | SPD ${p.spd}`));
    card.appendChild(hpInfo);

    const aguardandoTroca =
        (numeroTreinador === 1 && batalha.aguardandoTrocaT1) ||
        (numeroTreinador === 2 && batalha.aguardandoTrocaT2);

    if (!batalha.finalizada && aguardandoTroca && !t.cpu) {
        const boxTroca = el("div", "stack");
        boxTroca.appendChild(el("strong", undefined, "Pokémon desmaiado! Escolha o substituto:"));
        for (let i = 0; i < t.equipe.length; i++) {
            const membro = t.equipe[i];
            if (membro.hp > 0) {
                const btnSub = el("button", "btn btn-primary", `Enviar ${membro.nome} (HP ${membro.hp})`);
                btnSub.type = "button";
                btnSub.disabled = state.carregando;
                btnSub.addEventListener("click", () => {
                    void executarSubstituicao(batalha.sessaoId, numeroTreinador, i);
                });
                boxTroca.appendChild(btnSub);
            }
        }
        card.appendChild(boxTroca);
        return card;
    }

    if (!batalha.finalizada && !t.cpu && !batalha.aguardandoTrocaT1 && !batalha.aguardandoTrocaT2) {
        const acaoSelecionada = numeroTreinador === 1 ? state.acaoPendenteT1 : state.acaoPendenteT2;
        const ehPvp = !batalha.treinador1.cpu && !batalha.treinador2.cpu;

        // Golpes
        card.appendChild(el("div", "muted", "Golpes:"));
        const gridGolpes = el("div", "action-grid");
        p.golpes.forEach((nomeGolpe, idx) => {
            const ativo =
                acaoSelecionada?.tipo === "GOLPE" && acaoSelecionada.indiceGolpe === idx;
            const btn = el(
                "button",
                `btn ${ativo ? "btn-primary" : "btn-secondary"}`,
                nomeGolpe
            );
            btn.type = "button";
            btn.disabled = state.carregando;
            btn.addEventListener("click", () => {
                selecionarOuEnviarAcao(batalha, numeroTreinador, { tipo: "GOLPE", indiceGolpe: idx }, ehPvp);
            });
            gridGolpes.appendChild(btn);
        });
        card.appendChild(gridGolpes);

        // Itens manuais da Bag
        card.appendChild(el("div", "muted", "Mochila (limite de 2 usos por batalha):"));
        const gridBag = el("div", "bag-grid");
        const itens: Array<{ codigo: ItemTipoCodigo; label: string; qtd: number }> = [
            { codigo: "POTION", label: "Potion (+15% HP)", qtd: t.bag.pocoes },
            { codigo: "SUPER_POTION", label: "Super Potion (+35% HP)", qtd: t.bag.superPocoes },
            { codigo: "ANTIDOTO", label: "Antídoto (Limpa Status)", qtd: t.bag.antidotos },
            { codigo: "SAL_SHARD", label: "Sal Shard (Muda Terreno)", qtd: t.bag.revives }
        ];
        for (const item of itens) {
            const ativo = acaoSelecionada?.tipo === "ITEM" && acaoSelecionada.item === item.codigo;
            const btn = el(
                "button",
                `btn ${ativo ? "btn-primary" : "btn-secondary"}`,
                `${item.label} [${item.qtd}]`
            );
            btn.type = "button";
            btn.disabled = state.carregando || item.qtd <= 0;
            btn.addEventListener("click", () => {
                selecionarOuEnviarAcao(batalha, numeroTreinador, { tipo: "ITEM", item: item.codigo }, ehPvp);
            });
            gridBag.appendChild(btn);
        }
        card.appendChild(gridBag);

        // Troca tática se equipe > 1
        if (t.equipe.length > 1) {
            card.appendChild(el("div", "muted", "Troca tática de equipe:"));
            const rowTroca = el("div", "row");
            t.equipe.forEach((membro, idx) => {
                if (idx === t.indicePokemonAtivo) {
                    return;
                }
                const ativo =
                    acaoSelecionada?.tipo === "TROCAR_POKEMON" &&
                    acaoSelecionada.indicePokemon === idx;
                const btn = el(
                    "button",
                    `btn ${ativo ? "btn-primary" : "btn-secondary"}`,
                    `${membro.nome} (HP ${membro.hp})`
                );
                btn.type = "button";
                btn.disabled = state.carregando || membro.hp <= 0;
                btn.addEventListener("click", () => {
                    selecionarOuEnviarAcao(
                        batalha,
                        numeroTreinador,
                        { tipo: "TROCAR_POKEMON", indicePokemon: idx },
                        ehPvp
                    );
                });
                rowTroca.appendChild(btn);
            });
            card.appendChild(rowTroca);
        }
    }

    return card;
}

function criarBarraExecucaoTurno(batalha: EstadoBatalha): HTMLElement {
    const state = appStore.getState();
    const row = el("div", "row");

    if (!batalha.treinador1.cpu && !batalha.treinador2.cpu) {
        const resumo1 = descreverAcao(state.acaoPendenteT1);
        const resumo2 = descreverAcao(state.acaoPendenteT2);
        row.appendChild(
            el("span", "muted", `PvP — ${batalha.treinador1.nome}: ${resumo1} | ${batalha.treinador2.nome}: ${resumo2}`)
        );
        const btnExecutar = el("button", "btn btn-primary", "Executar Turno PvP");
        btnExecutar.type = "button";
        btnExecutar.disabled = state.carregando || !state.acaoPendenteT1 || !state.acaoPendenteT2;
        btnExecutar.addEventListener("click", () => {
            void executarTurnoApi(batalha.sessaoId, state.acaoPendenteT1, state.acaoPendenteT2);
        });
        row.appendChild(btnExecutar);
        return row;
    }

    if (batalha.treinador1.cpu && batalha.treinador2.cpu) {
        const btnTurnoCpu = el("button", "btn btn-secondary", "Executar 1 Turno (CPU vs CPU)");
        btnTurnoCpu.type = "button";
        btnTurnoCpu.disabled = state.carregando;
        btnTurnoCpu.addEventListener("click", () => {
            void executarTurnoApi(batalha.sessaoId, null, null);
        });
        row.appendChild(btnTurnoCpu);

        const btnSimular = el("button", "btn btn-primary", "Simular Batalha Completa");
        btnSimular.type = "button";
        btnSimular.disabled = state.carregando;
        btnSimular.addEventListener("click", () => {
            void executarSimulacao(batalha);
        });
        row.appendChild(btnSimular);
    }

    return row;
}

function selecionarOuEnviarAcao(
    batalha: EstadoBatalha,
    numeroTreinador: 1 | 2,
    acao: AcaoTurnoPayload,
    ehPvp: boolean
): void {
    if (ehPvp) {
        if (numeroTreinador === 1) {
            appStore.setState({ acaoPendenteT1: acao });
        } else {
            appStore.setState({ acaoPendenteT2: acao });
        }
        return;
    }

    if (numeroTreinador === 1) {
        void executarTurnoApi(batalha.sessaoId, acao, null);
    } else {
        void executarTurnoApi(batalha.sessaoId, null, acao);
    }
}

async function executarTurnoApi(
    sessaoId: string,
    acaoT1: AcaoTurnoPayload | null,
    acaoT2: AcaoTurnoPayload | null
): Promise<void> {
    await executarAcao(async () => {
        const state = appStore.getState();
        let atualizado: EstadoBatalha;
        if (state.batalhaEmTorneio && state.torneio) {
            atualizado = await torneioApi.executarTurnoConfronto(
                state.torneio.sessaoId,
                acaoT1,
                acaoT2
            );
            const torneioAtualizado = await torneioApi.consultar(state.torneio.sessaoId);
            appStore.setState({ torneio: torneioAtualizado });
        } else {
            atualizado = await batalhaApi.executarTurno(sessaoId, acaoT1, acaoT2);
        }

        const historico = atualizado.finalizada
            ? await batalhaApi.listarHistorico()
            : state.historicoResultados;

        appStore.setState({
            batalha: atualizado,
            acaoPendenteT1: null,
            acaoPendenteT2: null,
            historicoResultados: historico,
            logBatalha: [...state.logBatalha, ...atualizado.eventos]
        });
    });
}

async function executarSubstituicao(
    sessaoId: string,
    numeroTreinador: 1 | 2,
    indicePokemon: number
): Promise<void> {
    await executarAcao(async () => {
        const state = appStore.getState();
        let atualizado: EstadoBatalha;
        if (state.batalhaEmTorneio && state.torneio) {
            atualizado = await torneioApi.substituirPokemonConfronto(
                state.torneio.sessaoId,
                numeroTreinador,
                indicePokemon
            );
        } else {
            atualizado = await batalhaApi.substituirPokemon(
                sessaoId,
                numeroTreinador,
                indicePokemon
            );
        }
        appStore.setState({
            batalha: atualizado,
            logBatalha: [...state.logBatalha, ...atualizado.eventos]
        });
    });
}

async function executarSimulacao(batalha: EstadoBatalha): Promise<void> {
    await executarAcao(async () => {
        const state = appStore.getState();
        if (state.batalhaEmTorneio && state.torneio) {
            const torneioAtualizado = await torneioApi.simularConfrontoAtual(
                state.torneio.sessaoId
            );
            const batalhaAtualizada = await batalhaApi.consultar(batalha.sessaoId);
            const historico = await batalhaApi.listarHistorico();
            appStore.setState({
                torneio: torneioAtualizado,
                batalha: batalhaAtualizada,
                historicoResultados: historico,
                logBatalha: [...state.logBatalha, ...batalhaAtualizada.eventos],
                logTorneio: [...state.logTorneio, ...torneioAtualizado.eventos]
            });
            return;
        }

        const finalizada = await batalhaApi.simularCompleta(batalha.sessaoId);
        const historico = await batalhaApi.listarHistorico();
        appStore.setState({
            batalha: finalizada,
            historicoResultados: historico,
            logBatalha: [...finalizada.eventos]
        });
    });
}

function criarCardLogEHistorico(batalha: EstadoBatalha): HTMLElement {
    const state = appStore.getState();
    const card = el("div", "card grid-2");

    const colLog = el("div", "stack");
    colLog.appendChild(el("h3", undefined, "Log de Turnos e Eventos"));
    const logBox = el("div", "event-log");
    for (const ev of state.logBatalha) {
        const item = el("div", "event-item");
        item.appendChild(el("span", "event-tag", `[${ev.tipo}]`));
        item.appendChild(el("span", undefined, ev.mensagem));
        logBox.appendChild(item);
    }
    colLog.appendChild(logBox);
    card.appendChild(colLog);

    const colHist = el("div", "stack");
    const topoHist = el("div", "row");
    topoHist.appendChild(el("h3", undefined, "Histórico de Batalhas"));
    const btnRefresh = el("button", "btn btn-secondary", "Atualizar");
    btnRefresh.type = "button";
    btnRefresh.addEventListener("click", () => {
        void executarAcao(async () => {
            const historicoResultados = await batalhaApi.listarHistorico();
            appStore.setState({ historicoResultados });
        });
    });
    topoHist.appendChild(btnRefresh);
    colHist.appendChild(topoHist);

    const histBox = el("div", "event-log");
    if (state.historicoResultados.length === 0) {
        histBox.appendChild(el("div", "muted", `Sessão ${batalha.sessaoId.slice(0, 8)} — sem resultados salvos ainda.`));
    } else {
        for (const r of state.historicoResultados) {
            histBox.appendChild(
                el(
                    "div",
                    undefined,
                    `${r.vencedor} (${r.pokemonVencedor}) venceu ${r.perdedor} (${r.pokemonPerdedor}) em ${r.turnos} turno(s)`
                )
            );
        }
    }
    colHist.appendChild(histBox);
    card.appendChild(colHist);

    return card;
}

function descreverAcao(acao: AcaoTurnoPayload | null): string {
    if (!acao) {
        return "Aguardando escolha";
    }
    if (acao.tipo === "GOLPE") {
        return `Golpe #${acao.indiceGolpe + 1}`;
    }
    if (acao.tipo === "ITEM") {
        return `Item ${acao.item}`;
    }
    return `Troca #${acao.indicePokemon + 1}`;
}
