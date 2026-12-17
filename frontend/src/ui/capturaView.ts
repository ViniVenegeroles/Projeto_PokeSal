import { capturaApi } from "../api/capturaApi.js";
import { appStore } from "../state/appState.js";
import { el, executarAcao, limpar, mostrarSucesso } from "./dom.js";
import { criarSelectPokemon } from "./menuView.js";

export function renderCapturaView(container: HTMLElement): void {
    limpar(container);
    const state = appStore.getState();
    const wrapper = el("div", "grid-2");

    // Tentativa de captura avulsa
    const cardTentar = el("div", "card stack");
    cardTentar.appendChild(el("h2", undefined, "Tentativa de Captura"));
    cardTentar.appendChild(
        el("p", "muted", "Dispara uma tentativa de captura pela regra do servidor (70% para jogadores humanos).")
    );

    const form = el("form", "stack");
    const fTreinador = el("div", "field");
    fTreinador.appendChild(el("label", undefined, "Nome do Treinador"));
    const inputNome = el("input");
    inputNome.type = "text";
    inputNome.value = state.treinadorConsultaCaptura;
    inputNome.required = true;
    fTreinador.appendChild(inputNome);
    form.appendChild(fTreinador);

    const fInicial = el("div", "field");
    fInicial.appendChild(el("label", undefined, "Pokésal Inicial do Treinador"));
    const selectInicial = criarSelectPokemon(2);
    fInicial.appendChild(selectInicial);
    form.appendChild(fInicial);

    const fAlvo = el("div", "field");
    fAlvo.appendChild(el("label", undefined, "Pokésal Alvo da Captura"));
    const selectAlvo = criarSelectPokemon(1);
    fAlvo.appendChild(selectAlvo);
    form.appendChild(fAlvo);

    const btnCapturar = el("button", "btn btn-primary", "Lançar Tentativa de Captura");
    btnCapturar.type = "submit";
    btnCapturar.disabled = state.carregando || state.catalogo.length === 0;
    form.appendChild(btnCapturar);

    form.addEventListener("submit", (ev) => {
        ev.preventDefault();
        void executarAcao(async () => {
            const nome = inputNome.value.trim();
            const resultado = await capturaApi.tentarCaptura(
                { nome, numeroPokemon: Number(selectInicial.value), cpu: false },
                Number(selectAlvo.value)
            );
            const consulta = await capturaApi.listarPorTreinador(nome);
            appStore.setState({
                ultimaCaptura: resultado,
                treinadorConsultaCaptura: nome,
                capturasConsulta: consulta.capturas
            });
            mostrarSucesso(resultado.mensagem);
        });
    });

    cardTentar.appendChild(form);

    if (state.ultimaCaptura) {
        const resBox = el(
            "div",
            `banner ${state.ultimaCaptura.sucesso ? "banner-success" : ""}`
        );
        resBox.textContent = state.ultimaCaptura.mensagem;
        cardTentar.appendChild(resBox);
    }

    wrapper.appendChild(cardTentar);

    // Consulta de capturas por treinador
    const cardConsulta = el("div", "card stack");
    cardConsulta.appendChild(el("h2", undefined, "Capturas Registradas"));

    const formBusca = el("form", "row");
    const inputBusca = el("input");
    inputBusca.type = "text";
    inputBusca.value = state.treinadorConsultaCaptura;
    inputBusca.placeholder = "Nome do treinador";
    inputBusca.required = true;
    const btnBuscar = el("button", "btn btn-secondary", "Consultar");
    btnBuscar.type = "submit";
    formBusca.appendChild(inputBusca);
    formBusca.appendChild(btnBuscar);

    formBusca.addEventListener("submit", (ev) => {
        ev.preventDefault();
        void executarAcao(async () => {
            const nome = inputBusca.value.trim();
            const res = await capturaApi.listarPorTreinador(nome);
            appStore.setState({
                treinadorConsultaCaptura: res.treinador,
                capturasConsulta: res.capturas
            });
        });
    });

    cardConsulta.appendChild(formBusca);

    const listaBox = el("div", "event-log");
    if (state.capturasConsulta.length === 0) {
        listaBox.appendChild(
            el("div", "muted", `Nenhuma captura registrada para ${state.treinadorConsultaCaptura}.`)
        );
    } else {
        state.capturasConsulta.forEach((nomePoke, i) => {
            listaBox.appendChild(el("div", undefined, `${i + 1}. ${nomePoke}`));
        });
    }
    cardConsulta.appendChild(listaBox);

    wrapper.appendChild(cardConsulta);
    container.appendChild(wrapper);
}
