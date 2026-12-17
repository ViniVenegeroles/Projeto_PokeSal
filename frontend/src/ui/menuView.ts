import { batalhaApi } from "../api/batalhaApi.js";
import { catalogoApi } from "../api/catalogoApi.js";
import { torneioApi } from "../api/torneioApi.js";
import { appStore } from "../state/appState.js";
import { ConfiguracaoTreinador, ModoBatalha } from "../types.js";
import { criarBadgeTipo, el, executarAcao, limpar, mostrarSucesso } from "./dom.js";

let totalTorneioSelecionado: 4 | 8 = 4;
let preencherComCpuSelecionado = true;
let quantidadeConfiguradosTorneio = 1;

export function renderMenuView(container: HTMLElement): void {
    limpar(container);
    const state = appStore.getState();

    const wrapper = el("div", "stack");

    // Bloco 1: Clima/Terreno e Catálogo
    const resumoCard = el("div", "card stack");
    const resumoTopo = el("div", "row");
    resumoTopo.appendChild(el("h2", undefined, "Catálogo e Terreno da Arena"));
    const btnAtualizarTerreno = el("button", "btn", "Atualizar Clima/Terreno");
    btnAtualizarTerreno.type = "button";
    btnAtualizarTerreno.disabled = state.carregando;
    btnAtualizarTerreno.addEventListener("click", () => {
        void executarAcao(async () => {
            const terrenos = await catalogoApi.listarTerrenos();
            appStore.setState({ terrenos });
            mostrarSucesso(`Terreno atualizado: ${terrenos.terrenoAtual}.`);
        });
    });
    resumoTopo.appendChild(btnAtualizarTerreno);
    resumoCard.appendChild(resumoTopo);

    if (state.terrenos) {
        const info = el("div", "card-alt");
        info.appendChild(
            el(
                "div",
                undefined,
                `Terreno atual: ${state.terrenos.terrenoAtual} (${state.terrenos.dia ? "Dia" : "Noite"})`
            )
        );
        info.appendChild(el("div", "muted", state.terrenos.efeitoAtual));
        resumoCard.appendChild(info);
    }

    const gridCatalogo = el("div", "grid-3");
    for (const item of state.catalogo) {
        const card = el("div", "card-alt");
        const topo = el("div", "row");
        topo.appendChild(el("strong", undefined, `#${item.numero} ${item.pokemon.nome}`));
        topo.appendChild(criarBadgeTipo(item.pokemon.tipo));
        card.appendChild(topo);
        card.appendChild(
            el(
                "div",
                "stat-line",
                `HP ${item.pokemon.maxHp} | ATK ${item.pokemon.atk} | DEF ${item.pokemon.def} | SPD ${item.pokemon.spd}`
            )
        );
        card.appendChild(el("div", "muted", `Golpes: ${item.pokemon.golpes.join(", ")}`));
        gridCatalogo.appendChild(card);
    }
    resumoCard.appendChild(gridCatalogo);
    wrapper.appendChild(resumoCard);

    // Bloco 2: Nova Batalha (PvP / Humano vs CPU / CPU vs CPU)
    wrapper.appendChild(criarCardBatalha());

    // Bloco 3: Novo Torneio (4 ou 8 participantes)
    wrapper.appendChild(criarCardTorneio());

    container.appendChild(wrapper);
}

function criarCardBatalha(): HTMLElement {
    const state = appStore.getState();
    const card = el("div", "card stack");
    card.appendChild(el("h2", undefined, "Iniciar Batalha Rápida"));

    const tabs = el("div", "mode-tabs");
    const modos: Array<{ id: ModoBatalha; label: string }> = [
        { id: "pve", label: "Humano vs. Máquina" },
        { id: "pvp", label: "PvP (Humano vs. Humano)" },
        { id: "cpu", label: "Máquina vs. Máquina" }
    ];
    for (const m of modos) {
        const btn = el(
            "button",
            `btn btn-secondary ${state.modoBatalha === m.id ? "active" : ""}`,
            m.label
        );
        btn.type = "button";
        btn.addEventListener("click", () => {
            appStore.setState({ modoBatalha: m.id });
        });
        tabs.appendChild(btn);
    }
    card.appendChild(tabs);

    const form = el("form", "stack");
    const grid = el("div", "grid-2");

    const t1Cpu = state.modoBatalha === "cpu";
    const t2Cpu = state.modoBatalha !== "pvp";

    const cfg1 = criarBlocoTreinador(
        "Treinador 1",
        t1Cpu ? "Bot Alfa" : "Jogador 1",
        2,
        t1Cpu,
        "bat-t1"
    );
    const cfg2 = criarBlocoTreinador(
        "Treinador 2",
        t2Cpu ? "Bot Beta" : "Jogador 2",
        1,
        t2Cpu,
        "bat-t2"
    );

    grid.appendChild(cfg1.root);
    grid.appendChild(cfg2.root);
    form.appendChild(grid);

    const btnIniciar = el("button", "btn btn-primary", "Iniciar Batalha");
    btnIniciar.type = "submit";
    btnIniciar.disabled = state.carregando || state.catalogo.length === 0;
    form.appendChild(btnIniciar);

    form.addEventListener("submit", (ev) => {
        ev.preventDefault();
        void executarAcao(async () => {
            const c1 = cfg1.ler();
            const c2 = cfg2.ler();
            const batalha = await batalhaApi.iniciar(c1, c2);
            appStore.setState({
                batalha,
                batalhaEmTorneio: false,
                acaoPendenteT1: null,
                acaoPendenteT2: null,
                logBatalha: [...batalha.eventos],
                tela: "arena"
            });
        });
    });

    card.appendChild(form);
    return card;
}

function criarCardTorneio(): HTMLElement {
    const state = appStore.getState();
    const card = el("div", "card stack");
    card.appendChild(el("h2", undefined, "Iniciar Torneio (Chave Eliminatória)"));

    const opcoesRow = el("div", "row");

    const fieldTotal = el("div", "field");
    fieldTotal.appendChild(el("label", undefined, "Tamanho do Torneio"));
    const selectTotal = el("select");
    for (const n of [4, 8] as const) {
        const opt = el("option", undefined, `${n} Participantes`);
        opt.value = String(n);
        if (n === totalTorneioSelecionado) {
            opt.selected = true;
        }
        selectTotal.appendChild(opt);
    }
    selectTotal.addEventListener("change", () => {
        totalTorneioSelecionado = Number(selectTotal.value) === 8 ? 8 : 4;
        if (!preencherComCpuSelecionado) {
            quantidadeConfiguradosTorneio = totalTorneioSelecionado;
        }
        renderMenuView(document.getElementById("view-menu") as HTMLElement);
    });
    fieldTotal.appendChild(selectTotal);
    opcoesRow.appendChild(fieldTotal);

    const fieldPreencher = el("div", "field");
    fieldPreencher.appendChild(el("label", undefined, "Vagas restantes"));
    const labelCheck = el("label", "row");
    const chkCpu = el("input");
    chkCpu.type = "checkbox";
    chkCpu.checked = preencherComCpuSelecionado;
    chkCpu.addEventListener("change", () => {
        preencherComCpuSelecionado = chkCpu.checked;
        quantidadeConfiguradosTorneio = preencherComCpuSelecionado
            ? Math.min(quantidadeConfiguradosTorneio, totalTorneioSelecionado)
            : totalTorneioSelecionado;
        renderMenuView(document.getElementById("view-menu") as HTMLElement);
    });
    labelCheck.appendChild(chkCpu);
    labelCheck.appendChild(el("span", undefined, "Preencher automaticamente com CPU"));
    fieldPreencher.appendChild(labelCheck);
    opcoesRow.appendChild(fieldPreencher);

    if (preencherComCpuSelecionado) {
        const fieldQtd = el("div", "field");
        fieldQtd.appendChild(el("label", undefined, "Participantes manuais"));
        const selectQtd = el("select");
        for (let i = 1; i <= totalTorneioSelecionado; i++) {
            const opt = el("option", undefined, `${i} participante(s)`);
            opt.value = String(i);
            if (i === quantidadeConfiguradosTorneio) {
                opt.selected = true;
            }
            selectQtd.appendChild(opt);
        }
        selectQtd.addEventListener("change", () => {
            quantidadeConfiguradosTorneio = Number(selectQtd.value);
            renderMenuView(document.getElementById("view-menu") as HTMLElement);
        });
        fieldQtd.appendChild(selectQtd);
        opcoesRow.appendChild(fieldQtd);
    }

    card.appendChild(opcoesRow);

    const form = el("form", "stack");
    const qtd = preencherComCpuSelecionado
        ? quantidadeConfiguradosTorneio
        : totalTorneioSelecionado;

    const listaInputs: Array<() => ConfiguracaoTreinador> = [];
    const listaContainer = el("div", "stack");
    for (let i = 0; i < qtd; i++) {
        const bloco = criarBlocoTreinadorTorneio(i + 1);
        listaContainer.appendChild(bloco.root);
        listaInputs.push(bloco.ler);
    }
    form.appendChild(listaContainer);

    const btnCriar = el("button", "btn btn-primary", "Criar Torneio");
    btnCriar.type = "submit";
    btnCriar.disabled = state.carregando || state.catalogo.length === 0;
    form.appendChild(btnCriar);

    form.addEventListener("submit", (ev) => {
        ev.preventDefault();
        void executarAcao(async () => {
            const participantes = listaInputs.map((fn) => fn());
            const torneio = await torneioApi.criar(
                participantes,
                totalTorneioSelecionado,
                preencherComCpuSelecionado
            );
            appStore.setState({
                torneio,
                logTorneio: [...torneio.eventos],
                ultimaCaptura: null,
                tela: "torneio"
            });
        });
    });

    card.appendChild(form);
    return card;
}

function criarBlocoTreinador(
    titulo: string,
    nomePadrao: string,
    pokemonPadrao: number,
    cpuPadrao: boolean,
    prefixId: string
): { root: HTMLElement; ler: () => ConfiguracaoTreinador } {
    const box = el("div", "card-alt stack");
    box.appendChild(el("h3", undefined, titulo));

    const fNome = el("div", "field");
    fNome.appendChild(el("label", undefined, "Nome do Treinador"));
    const inputNome = el("input");
    inputNome.type = "text";
    inputNome.id = `${prefixId}-nome`;
    inputNome.value = nomePadrao;
    inputNome.required = true;
    fNome.appendChild(inputNome);
    box.appendChild(fNome);

    const fPoke = el("div", "field");
    fPoke.appendChild(el("label", undefined, "Pokésal Inicial"));
    const selectPoke = criarSelectPokemon(pokemonPadrao);
    selectPoke.id = `${prefixId}-poke`;
    fPoke.appendChild(selectPoke);
    box.appendChild(fPoke);

    const labelCpu = el("label", "row");
    const chkCpu = el("input");
    chkCpu.type = "checkbox";
    chkCpu.checked = cpuPadrao;
    labelCpu.appendChild(chkCpu);
    labelCpu.appendChild(el("span", undefined, "Controlado pela máquina (CPU)"));
    box.appendChild(labelCpu);

    return {
        root: box,
        ler: () => ({
            nome: inputNome.value.trim(),
            numeroPokemon: Number(selectPoke.value),
            cpu: chkCpu.checked
        })
    };
}

function criarBlocoTreinadorTorneio(indice: number): {
    root: HTMLElement;
    ler: () => ConfiguracaoTreinador;
} {
    const row = el("div", "participant-row");

    const inputNome = el("input");
    inputNome.type = "text";
    inputNome.value = indice === 1 ? "Ash" : `Treinador ${indice}`;
    inputNome.required = true;
    inputNome.placeholder = `Participante ${indice}`;

    const selectPoke = criarSelectPokemon(((indice - 1) % 6) + 1);

    const labelCpu = el("label", "row");
    const chkCpu = el("input");
    chkCpu.type = "checkbox";
    chkCpu.checked = indice > 1 && !preencherComCpuSelecionado;
    labelCpu.appendChild(chkCpu);
    labelCpu.appendChild(el("span", undefined, "CPU"));

    row.appendChild(inputNome);
    row.appendChild(selectPoke);
    row.appendChild(labelCpu);

    return {
        root: row,
        ler: () => ({
            nome: inputNome.value.trim(),
            numeroPokemon: Number(selectPoke.value),
            cpu: chkCpu.checked
        })
    };
}

export function criarSelectPokemon(selecionado: number): HTMLSelectElement {
    const select = el("select");
    const catalogo = appStore.getState().catalogo;
    for (const item of catalogo) {
        const opt = el(
            "option",
            undefined,
            `#${item.numero} ${item.pokemon.nome} (${item.pokemon.tipo})`
        );
        opt.value = String(item.numero);
        if (item.numero === selecionado) {
            opt.selected = true;
        }
        select.appendChild(opt);
    }
    return select;
}
