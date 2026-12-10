# Análise UX/UI — Totem Passagem Express

> Revisão crítica do working copy da branch `feature/rodoviario-ajustes` (09/12/2026). Foco no fluxo **barco**, que vai para produção na sexta. O ônibus aparece numa seção separada, com prioridade menor.
> As linhas de código citadas são aproximadas (`~`) porque o working copy tem alterações não commitadas.
> Os contrastes foram calculados pela fórmula WCAG 2.x a partir dos hex reais de `theme/Color.kt`.

Legenda:
- **Severidade:** Crítico / Alto / Médio / Baixo.
- **Esforço:** P (até meio dia) / M (1–2 dias) / G (3 dias ou mais).
- **Sexta?** Sim = obrigatório antes de produção. Não = backlog.

---

## 1. Resumo executivo — top 10 para sexta (ordem de prioridade)

| # | Ação | Onde | Sev. | Esf. |
|---|------|------|------|------|
| 1 | **Timeout global de inatividade**: aviso "Ainda está aí?" com contagem de 20 s, depois limpa tudo e volta para o Idle. Hoje não existe; dados pessoais ficam na tela até o próximo cliente. | `app/ui/TotemApp.kt`, `TotemRootViewModel.kt` | Crítico | M |
| 2 | **Lookup por CPF não pode preencher dados de terceiros**: nome, celular e nascimento aparecem para qualquer pessoa que digite um CPF (risco LGPD). Mascarar ("D**** S****") ou só confirmar. | `PassengerViewModel.kt ~350-415` | Crítico | P |
| 3 | **Remover o `OutlinedTextField` nativo do pagamento**: ele abre o teclado do sistema no totem. Trocar pelo `TotemInputField` + teclado próprio. | `PaymentScreen.kt ~930-960` | Alto | P |
| 4 | **Pix com 30 min de espera trava o totem**: reduzir para 5–10 min e combinar com o aviso de inatividade. | `PaymentViewModel.kt ~637` | Alto | P |
| 5 | **Cancelar/Início pedem confirmação**, e o Cancelar fica visualmente diferente do Voltar. Hoje os dois resetam na hora e têm o mesmo visual. | `TotemScaffold.kt ~107-133`, `TotemStatusBar.kt ~103-125`, `TotemButton.kt ~412-471` | Alto | P |
| 6 | **Laranja nunca como cor de texto nem como fundo de texto branco**. Casos: chip "Etapa x de y", tagline do Idle, pill EN. Contraste de 2,0 a 2,3:1. | `TotemScaffold.kt ~163-172`, `IdleScreen.kt ~266`, `TotemStatusBar.kt ~154` | Alto | P |
| 7 | **Documento alfanumérico**: passaporte e RG com dígito "X" não podem ser digitados (teclado sempre numérico). | `PassengerScreen` / `keypadContentFor` | Alto | P |
| 8 | **Teclado: incluir â ê ô à, hífen e apóstrofo** (Antônio, Ângela, Conceição-Silva, D'Ávila). | `TotemKeypad.kt ~322` | Alto | P |
| 9 | **Esconder a engrenagem de Configurações do Idle**. Ela é pública, convida a mexer e já existe o long-press secreto. | `IdleScreen.kt ~184-190` | Alto | P |
| 10 | **Legibilidade mínima**: nenhum texto abaixo de 16 sp. `InkMuted` vai para #5F5A52, bordas de controles para ≥3:1, steppers do cômodo para 56–64 dp. | `Type.kt`, `Color.kt`, `RoomScreen.kt ~546-572` | Alto | P–M |

Também valem para sexta, se sobrar tempo:
- Legenda do mapa de assentos sem depender só de cor.
- Total parcial na tela de cômodo.
- Home com CTA grande (ver §4, opção A).
- Tela de falha de impressão sem timeout.
- Tela de impressão sem tradução EN.

---

## 2. Princípios pesquisados

1. **Contraste.** Texto normal exige 4,5:1 e texto grande (≥24 px, ou ≥18,5 px em negrito) exige 3:1. Não se arredonda: 4,499:1 reprova. 4,5:1 compensa uma visão de cerca de 20/40, típica aos 80 anos; 7:1 (AAA) compensa 20/80 [4]. Num porto claro, com reflexo, e com público idoso, o alvo do totem deve ser **7:1 para texto informativo**.
2. **Contraste não-textual.** Bordas de controles e indicadores de estado (selecionado, foco) precisam de 3:1 contra o fundo [5].
3. **Cor não pode ser o único código** (WCAG 1.4.1). Usar padrão, texto ou ícone e testar com simulador de daltonismo [17][19].
4. **Tempo.** Kiosk deve perguntar "ainda está aí?", dar cerca de 20 s e, se a pessoa responder, voltar ao estado exato [3]. A expiração também é uma questão de privacidade num terminal compartilhado.
5. **Alvo de toque.** Mínimo de 48×48 dp com 8 dp de espaço (Android) [10]; 1×1 cm físico [9]. A ponta do dedo adulto mede 1,6–2 cm [9]. Nas bordas e cantos a precisão cai e os alvos precisam ser maiores (7 mm de espaçamento no centro, 10–12 mm nas bordas) [11]. Steppers: botões ≥1 cm, separados, com +/− horizontais [12].
6. **Funcionalidade fechada** (EN 301 549 cl. 5.1). O totem precisa ser usável sem tecnologia assistiva acoplada, e qualquer fala deve poder ser interrompida e repetida [2]. Texto com no mínimo cerca de 4,8 mm de altura, alto contraste e opção de ampliar [6].
7. **Baixo letramento.** Telas-chave com linguagem de 6º ano, coluna única, navegação linear, sem texto em movimento. Reescrever o conteúdo subiu o sucesso de 46% para 82% [14].
8. **Idosos em máquinas de bilhete.** Interface passo a passo (wizard) eliminou a diferença de eficácia entre idosos e jovens [15]. Muitos idosos travam já no primeiro toque; ajudam mais contraste, interface simples e voz [15].
9. **Prevenção de erro e status.** Restrições e bons padrões evitam deslizes [13]. Confirmação só em ação destrutiva, porque confirmação demais vira ruído [13]. Espera de 2–10 s pede spinner; acima de 10 s, progresso explícito [13].
10. **Papéis de cor.** 60-30-10: fundo, superfícies e acento reservado para a ação principal [17]. Material 3 define primary, secondary e tertiary, cada um com uma cor "on-" e um "container" [18]. A segunda cor da marca cabe como *tertiary*, usada em badges e acentos, nunca em texto pequeno.
11. **Dark patterns em upsell.** Recusar um adicional exigindo vários toques, ou com botão menos destacado, é classificado como dark pattern em auditoria de kiosk [arXiv 2603.03218].
12. **Brilho.** Kiosk indoor precisa de 350–450 nits; telas com ≤500 nits sofrem sob sol direto [ViewSonic/Advantech]. Contraste alto no software compensa parte disso.

---

## 3. Sistema de cores

### 3.1 Diagnóstico

O dono chama a segunda cor de "amarelo", mas no código ela é **laranja #FF9100** (`BrandOrange`/`Highlight`). O comentário em `TotemStatusBar.kt ~132` também diz "amarelo". A dificuldade vem daí: #FF9100 é uma cor clara e saturada, que **não serve para texto nem para fundo de texto branco**. Ao mesmo tempo, o app a usa em lugares de informação: o chip de etapa, a barra de progresso, a tagline e a pill EN. Em vez de acento, ela virou uma segunda cor primária.

Contrastes calculados:

| Par (texto/elemento → fundo) | Ratio | WCAG | Onde aparece |
|---|---|---|---|
| Branco → #0311CA (Accent) | **10,84** | AAA ✔ | Botões primários |
| #0311CA → branco | 10,84 | AAA ✔ | Textos/links azuis |
| Ink #1A1814 → branco | 17,73 | AAA ✔ | Texto principal |
| Ink2 #4A4640 → branco | 9,37 | AAA ✔ | Texto secundário |
| **Branco → #FF9100** | **2,26** | ✘ | Pill EN (`TotemStatusBar ~154`) |
| **#FF9100 → #FFEFD9** (HighlightTint) | **2,00** | ✘ | Chip "Etapa x de y" (`TotemScaffold ~163-172`) |
| **#FF9100 → branco** | **2,26** | ✘ | Tagline do Idle (`IdleScreen ~266`) |
| Ink #1A1814 → #FF9100 | 7,85 | AAA ✔ | *Uso correto possível*: badge laranja com texto escuro |
| HighlightInk #9A4A00 → branco | 6,26 | AA ✔ | Alternativa para texto "laranja" |
| HighlightInk #9A4A00 → #FFEFD9 | 5,55 | AA ✔ | Chip de etapa corrigido |
| **InkMuted #8A857C → branco** | **3,67** | ✘ (texto normal) | Subtítulos, datas, labels, rodapés |
| InkMuted → PaperWarm #FAF7F0 | 3,43 | ✘ | idem |
| **InkSoft #C7C2B8 → branco** | **1,77** | ✘ | Nome do porto no Idle (`IdleScreen ~368-385`), texto de botão desabilitado |
| InkSoft → PaperDim #F4F0E6 | 1,56 | ✘ | Botão desabilitado |
| **Hairline #E8E4DC → branco** | **1,27** | ✘ 1.4.11 | Borda de pills de filtro, cards, inputs |
| Neutral400 #AFA89E → branco | 2,35 | ✘ 1.4.11 | Borda de foco do input de passageiro |
| AccentSoft #B3B8F0 → branco | 1,90 | ✘ 1.4.11 | Bordas/realces suaves |
| **Branco → #22C55E** (assento livre) | **2,28** | ✘ | `RoomScreen ~155-188, 773-785` |
| **Branco → #9CA3AF** (indisponível) | **2,54** | ✘ | idem |
| Branco → BusCard #E95408 | 3,66 | só texto grande | Card ônibus (texto de 51 sp passa, a pill/descrição de 21 sp regular não) |
| Branco → BoatCard #111BBC | 11,01 | AAA ✔ | Card barco |
| Error #C24714 → branco | 4,99 | AA ✔ | Erros (aceitável; ideal ≥7) |
| Success #2E7D32 → branco | 5,13 | AA ✔ | |
| WarningDark #8A3F00 → WarningLight | 6,44 | AA ✔ | Aviso do cartão |

Outros problemas de cor:
- **Zebra azul/laranja nos cards de viagem** (`TripScreen.kt ~760`, alternando `AccentTint`/`HighlightTint`). Sugere uma categoria que não existe ("as laranjas são promoção?"), gera ruído visual e dificulta a varredura. Leitores de baixo letramento leem palavra por palavra e têm campo visual estreito [14]. O fundo tem que ser neutro e constante.
- **Todas as teclas do teclado têm borda azul de 1,5 dp** (`TotemKeypad.kt ~456`). Quarenta contornos azuis competem com o conteúdo. A borda deveria ser neutra, com o azul reservado para Confirmar/foco.
- **Tudo azul é clicável e tudo é azul.** Chips, ícones de etapa, total, botões e bordas de tecla usam o mesmo azul, que deixa de sinalizar o que é ação.

### 3.2 Paleta recomendada (principal): "Azul manda, laranja sinaliza"

60% neutro claro, 30% superfícies brancas com bordas visíveis, 10% azul para ação. O laranja vira *tertiary*: só preenchimento de badges e ilustração, sempre com texto escuro, e no máximo cerca de 5% da tela.

| Papel (M3) | Token | Hex | Uso | Contraste de referência |
|---|---|---|---|---|
| primary | Accent | **#0311CA** (manter) | Botão primário, seleção, foco, links | branco sobre: 10,84 |
| onPrimary | — | #FFFFFF | Texto em botão primário | |
| primaryContainer | AccentTint | #E6E7FA | Fundo de item selecionado, chip ativo | #0311CA sobre: 8,87 |
| tertiary | Highlight | **#FF9100** (manter, só preenchimento) | Badge "Hoje", "Últimas vagas", progresso concluído, ilustração | Ink sobre: 7,85 |
| onTertiary | Ink | #1A1814 | Texto *sobre* laranja | |
| tertiaryText | HighlightInk | #9A4A00 | Se precisar de texto "laranja" | branco: 6,26 |
| background | PaperWarm | #FAF7F0 | Fundo de tela | |
| surface | Paper | #FFFFFF | Cards, campos | |
| onSurface | Ink | #1A1814 | Texto principal | 17,73 |
| onSurfaceVariant | **InkMuted novo** | **#5F5A52** | Texto secundário (datas, subtítulos) | 6,84 |
| outline | **Outline novo** | **#8F8A80** | Borda de controles clicáveis (inputs, pills, cards selecionáveis) | 3,43 ✔ 1.4.11 |
| outlineVariant | Hairline | #E8E4DC | Só divisores decorativos (nunca borda de controle) | |
| disabled | — | fundo #EDEAE3 + texto #767068 + ícone de cadeado ou dica "complete X" | | texto 4,9 |
| error | Error | #C24714 (ou #B3261E se quiser ≥5,5) | Mensagens de erro + ícone | 4,99 |
| success | Success | #2E7D32 / alternativa #15803D | Confirmações | 5,13 / 5,02 |

Regras de uso para o time:
1. Laranja nunca é cor de texto, nunca é fundo de texto branco e nunca aparece em mais de um elemento por tela além da ilustração.
2. O azul cheio aparece em **um único elemento por tela**: o CTA principal (60-30-10 [17]). O resto do azul fica em contorno ou em container.
3. Nada informativo abaixo de 4,5:1, e o alvo é 7:1 [4].
4. Estados de seleção sempre têm **cor + forma/ícone** (check, X) [5][17].

Mapa de assentos e cômodos (substitui verde/cinza com texto branco):

| Estado | Fundo | Borda | Texto/ícone | Contraste |
|---|---|---|---|---|
| Livre | #FFFFFF | 2 dp #0311CA | número em #0311CA | 10,84 |
| Selecionado | #0311CA | — | número branco + ✓ | 10,84 |
| Indisponível | #EDEAE3 | — | número #767068 riscado + ✕ | 4,9 (inativo é isento, mas o ícone ajuda) |

Se quiser manter o verde para "livre": use #15803D com texto branco (5,02), sempre acompanhado do ícone.

### 3.3 Alternativa A — "Duas cores de marca, com o laranja só no CTA de compra"
- Azul #0311CA para estrutura: header, seleção, foco, progresso.
- Laranja #FF9100 com **texto Ink #1A1814** (7,85:1) só nos CTAs de avançar/comprar ("Comprar passagem", "Avançar", "Pagar agora").
- Prós: forte presença da marca, CTA muito visível no porto.
- Contras: botão laranja com texto preto foge do padrão de banco/gov.br e exige disciplina para não espalhar o laranja. O texto branco no laranja **continua proibido** (2,26).

### 3.4 Alternativa B — "Neutro + azul, laranja só no logo"
- Interface 100% neutra + azul, como gov.br, que segue 1.4.3/1.4.6/1.4.11 [19].
- O laranja fica restrito ao logo e às ilustrações dos cards de modalidade.
- Prós: máxima clareza e facilidade de manutenção; a marca continua no logo.
- Contras: menos calor visual. O Idle precisa compensar com ilustração e foto.

**Recomendação:** a principal (3.2) para sexta, porque muda poucos tokens e corrige todas as reprovações. A Alternativa B é a escolha se o time continuar com dificuldade de usar o laranja.

---

## 4. Home / atração

### 4.1 Situação atual
- **Uma modalidade** (`IdleScreen.kt`):
  - Logo, depois a tagline laranja de 22 sp (2,26:1) com o texto "embarque em menos de um minuto". **A promessa não se cumpre**: o fluxo tem 4 etapas e Pix.
  - Seta pulsando e "TOQUE PARA COMEÇAR" com alpha oscilando entre 0,4 e 1 (`~344-366`). No mínimo do alpha o contraste cai, e texto em movimento atrapalha leitores lentos [14].
  - Toque em qualquer lugar inicia. Nada indica "é aqui que compro passagem de barco".
  - Nome do porto em InkSoft (1,77:1).
  - Engrenagem pública (InkMuted) que leva às Configurações.
- **Duas modalidades:** "Como você quer viajar?" e dois `ModalidadeCard`. Está bom; o problema é só a cor do ônibus (ver §3).
- **Não há attract loop.** A tela fica estática e não comunica o que o totem vende para quem passa a 3 m.
- `BenefitCards` existem mas não são usados (texto de 10 sp).

### 4.2 Opções para modalidade única (escolher uma)

**Opção A — Card herói único (recomendada para sexta, esforço P)**
- Reaproveitar o `ModalidadeCard` do barco em tamanho grande: cerca de 60% da altura, ilustração do rio, título "Passagens de barco" com 56–64 sp e botão branco real "Comprar passagem →" de 96 dp de altura.
- Acima do card: logo e uma frase curta em Ink: "Compre aqui sua passagem de barco".
- Abaixo do card: "Pague com Pix ou cartão" com ícones, e o nome do porto em #5F5A52.
- Vantagem: consistência com o modo de duas modalidades. Quando o ônibus entrar, o card só divide espaço.

**Opção B — Tela de atração em 3 passos (esforço M)**
- Headline enorme: "Compre sua passagem de barco aqui".
- Faixa de 3 pictogramas numerados: ① Escolha a viagem ② Informe os passageiros ③ Pague no Pix ou cartão e retire o bilhete. Isso antecipa o wizard, que comprovadamente ajuda idosos [15].
- CTA de 96–120 dp "Começar" em azul cheio, centralizado no terço inferior do alcance confortável, longe das bordas [11].
- Botões de idioma grandes ("Português" / "English") com bandeira, na própria home.

**Opção C — Próximas saídas como vitrine (esforço M/G)**
- Lista das 3–5 próximas saídas (destino, horário, preço "a partir de"), cada uma tocável e levando direto ao cômodo daquela viagem.
- Embaixo, o botão "Ver todas as viagens".
- É a mais útil para quem já sabe o destino, mas exige dados atualizados e cache.

### 4.3 Attract loop e CTA (para todas as opções)
- Substituir o texto pulsante por um **botão real** e estático, de 96 dp ou mais.
- Para movimento, use um elemento decorativo, como a ilustração do barco balançando de leve. Nunca o texto [14].
- Attract loop simples: depois de 60 s em idle, alternar suavemente (crossfade de 8–10 s) entre 2–3 painéis:
  1. "Passagens de barco aqui"
  2. "Pague com Pix" com o ícone do Pix
  3. "Leve o bilhete impresso e no celular"
- Qualquer toque leva ao fluxo, ou seja, o primeiro toque já conta como "Começar".
- Trocar a tagline por algo verdadeiro e simples: "Compre sua passagem sem fila." Linguagem de 6º ano [14].
- Duas modalidades: manter os cards e mudar a cor do card ônibus (§8).

---

## 5. Fluxo barco, tela a tela

### 5.0 Chrome comum (header, rodapé, status bar)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| C1 | **Sem timeout de inatividade global** | `TotemApp.kt`, `TotemRootViewModel.kt` (confirmado por grep: não existe) | Kiosk compartilhado; WCAG 2.2.1 pede aviso e cerca de 20 s para estender [3]; dados pessoais (nome, CPF, celular) ficam expostos | Detectar toque global (`pointerInput` no root). Após **60 s** sem toque nas telas de dados (90 s no Pix), abrir o diálogo "Ainda está aí?" com contagem regressiva grande de 20 s e o botão "Sim, continuar". Ao zerar, chamar `resetToIdle()` e limpar os ViewModels. No Idle e no Print/Done não dispara. | Crítico | M | **Sim** |
| C2 | Cancelar e Início resetam sem confirmar | `TotemScaffold.kt ~107-133`, `TotemStatusBar.kt ~103-125` | Ação destrutiva irreversível pede confirmação; confirmar *só* aqui evita fadiga [13] | Diálogo "Cancelar a compra? Os dados serão apagados." com os botões [Continuar comprando] (primário) e [Sim, cancelar] | Alto | P | **Sim** |
| C3 | Cancelar tem o mesmo visual de Voltar (pill azul contornada) | `TotemButton.kt ~412-471` | Ação segura e destrutiva visualmente iguais causam deslize [13] | Voltar: contornado neutro com "‹ Voltar". Cancelar: texto em Error #C24714 com ícone ✕, sem preenchimento, separado do Voltar por 24 dp ou mais | Alto | P | **Sim** |
| C4 | Botões Início e Filtro de 48 dp com ícone de 22 dp, no canto superior | `TotemStatusBar.kt ~103-125` | Os cantos são a área de menor precisão [11]; 48 dp é o mínimo, não o alvo | 64 dp com rótulo de texto ("Início") | Médio | P | Não |
| C5 | Pill EN com texto branco sobre laranja (2,26) e pills de 40 dp | `TotemStatusBar.kt ~154, ~175` | 1.4.3 [4]; alvo abaixo de 48 dp [10] | Pill ativa em azul com texto branco, inativa em branco com borda #8F8A80; altura de 56 dp; rótulos "PT"/"EN" com bandeira | Alto | P | **Sim** |
| C6 | `contentDescription` "Início"/"Filtros" hardcoded | `TotemStatusBar.kt` | i18n e leitor de tela | Mover para strings.xml | Baixo | P | Não |
| C7 | Chip "Etapa x de y" com laranja sobre HighlightTint (2,00:1) e progresso laranja | `TotemScaffold.kt ~163-181` | 1.4.3 [4] | Texto #9A4A00 (5,55) ou Ink. Progresso: concluído em azul, atual em laranja, pendente em #D6D1C7. Segmentos de 12 dp de altura | Alto | P | **Sim** |
| C8 | Subtítulo do StepHeader em InkMuted (3,67) | `TotemScaffold.kt ~144-226` | 1.4.3 | Token InkMuted para #5F5A52 (6,84) | Alto | P | **Sim** |
| C9 | Botão primário desabilitado sem explicar o motivo (InkSoft sobre PaperDim, 1,56) | `TotemButton.kt` | Visibilidade do status [13]; idoso não entende por que "não funciona" | Manter clicável. Ao tocar, rolar até o primeiro problema e destacá-lo ("Escolha pelo menos 1 lugar"). Se ficar desabilitado, usar texto #767068 e uma dica acima do botão | Médio | P | Sim se der |
| C10 | Labels de botão em 16 sp e labels de campo em 11–12 sp em caixa alta com letter-spacing | `Type.kt` (labelSmall 11, labelMedium 12, bodySmall 13) | O mínimo de cerca de 4,8 mm de altura de texto [6] fica perto de 18–20 sp numa tela de 800 dp; caixa alta reduz a legibilidade para quem tem pouco letramento [14] | Piso de **16 sp** para qualquer texto e de 18 sp para labels de campo; botões com 20 sp semibold; sem caixa alta em labels (sentence case) | Alto | M | **Sim** (tokens) |
| C11 | Fonte do sistema (TODO Inter) | `Type.kt` | Consistência entre aparelhos | Embutir Inter, ou Atkinson Hyperlegible para números/documentos | Baixo | P | Não |

### 5.1 Etapa 1: Viagem (`feature/trip/TripScreen.kt`)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| T1 | Zebra AccentTint/HighlightTint nos cards | `~760` | Ruído e falso significado [14][17] | Todos os cards em branco com borda #8F8A80 de 1 dp e sombra leve; no toque, borda azul | Médio | P | **Sim** (1 linha) |
| T2 | Preço sem contexto: mostra "PIX" e é o preço de vitrine | `TripCard ~753-836` | Expectativa quebrada gera abandono no pagamento | "a partir de R$ X" e, abaixo, "por pessoa"; remover "PIX" ou trocar por "no Pix" se for de fato mais barato | Alto | P | **Sim** |
| T3 | Duração no formato "48H00" | TripCard | Linguagem simples [14] | "48 horas" / "1 dia e 2 h" | Baixo | P | Sim (trivial) |
| T4 | Data em InkMuted 15 sp; labels de horário em labelSmall 11 sp | TripCard | Contraste e tamanho [4][6] | Data em Ink2 18 sp; "Saída 08:00" em linha única de 20 sp | Médio | P | Sim |
| T5 | Pills de filtro com borda Hairline (1,27:1), parecem texto e não botão; labels de 11 sp em caixa alta | `FilterButtonsRow ~337-418` | 1.4.11 [5]; affordance | Borda #8F8A80, ícone de chevron, 56–64 dp de altura, label 18 sp | Médio | P | Sim |
| T6 | FilterDialog exige selecionar e depois "Aplicar" | `TripScreen` FilterDialog | Passo extra; idoso esquece de aplicar | Aplicar ao tocar na opção e fechar o diálogo | Médio | P | Não |
| T7 | Calendário: células de 15 sp com 2 dp de gap, setas de 40 dp, dias da semana em 11 sp, diálogo estreito | `CalendarPicker ~611, ~651-730` | Alvo e espaçamento [10][11] | Antes do calendário, uma **faixa de datas rápidas** "Hoje · Amanhã · Sáb 12 · Dom 13 · Outra data". Calendário com largura de 90%, células ≥64 dp, gap de 8 dp, setas de 64 dp, dias passados desabilitados [13] | Médio | M | Não (faixa rápida é P: sim se der) |
| T8 | Busca de destino usa o teclado alfa (insensível a acento, ok) | Trip | — | Mostrar sugestões a partir da 1ª letra, com lista de destinos frequentes antes de digitar | Baixo | M | Não |
| T9 | Animação escalonada dos cards | TripCard | Movimento atrasa a leitura [14] | Reduzir para 150 ms total ou remover | Baixo | P | Não |
| T10 | Estado vazio com a próxima viagem disponível | Trip | ✔ Bom | Manter | — | — | — |
| T11 | Etapa 1 sem Cancelar (`showCancel=false`) | `TotemNavHost` | Saída clara | OK desde que o botão Início exista (com confirmação, C2) | Baixo | — | — |

### 5.2 Etapa 2: Cômodo (`feature/room/RoomScreen.kt`)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| R1 | Steppers de quantidade com **36 dp** | `QtyStepper ~546-572` | Abaixo dos 48 dp [10] e de 1 cm [12] | Botões de 64 dp, ícones +/− de 32 dp, 16 dp de distância do número, número em 28 sp; "−" desabilitado no zero [12] | Alto | P | **Sim** |
| R2 | Sem total parcial: `SelectedSection` está definido (`~671`) mas não é usado | RoomScreen | Visibilidade do status [13]; o usuário só descobre o valor no pagamento | Barra fixa acima do rodapé: "2 lugares · R$ 360,00" com o botão Avançar. Reaproveitar `SelectedSection` | Alto | P | **Sim** |
| R3 | Legenda e assentos: verde #22C55E e cinza #9CA3AF com texto branco (2,28 e 2,54); swatches de 28 dp e labels de 11 sp | `~155-188, ~773-785` | 1.4.3 + 1.4.1 (só cor) [4][17] | Tabela de estados de §3.2 (forma + ícone); legenda em 18 sp | Alto | P | **Sim** |
| R4 | Cômodo indisponível só com alpha 0,5; o plural "Esgotado" existe mas não é usado | RoomCard `~384-486` | Estado ambíguo | Selo "Esgotado" em texto escuro sobre #EDEAE3 + ícone; card não clicável | Médio | P | Sim |
| R5 | CapacityBadge ambíguo (ícone de 14 dp, 11 sp) | RoomCard | Lê-se como "quantos já tem"? | "Até 4 pessoas" por extenso, 16 sp, ícone de 24 dp | Médio | P | Sim |
| R6 | Tocar no card soma +1 | RoomCard | Toque acidental adiciona item sem perceber | Manter, mas com feedback (animação no contador + total parcial R2). Se R2 não entrar, desligar | Médio | P | Sim (com R2) |
| R7 | SeatChip de 80 dp e TripInfoBanner | Room | ✔ Bom | Manter | — | — | — |
| R8 | Avançar desabilitado até selecionar | Rodapé | Ver C9 | Mensagem "Escolha pelo menos 1 lugar" | Médio | P | Sim se der |

### 5.3 Etapa 3: Passageiros (`feature/passenger/`)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| P1 | **Lookup por CPF preenche nome completo, celular e nascimento** de qualquer CPF digitado. O subtítulo diz "Buscamos seus dados automaticamente" | `PassengerViewModel.kt ~350-415` | LGPD: exposição de dados pessoais de terceiros em terminal público, enumeração de CPFs | Mostrar o nome mascarado ("ANT**** S**** C****") e pedir confirmação ("É você?"). **Nunca** preencher celular ou nascimento; a pessoa digita. Ou preencher só o nome, mascarado até a confirmação, e exigir o nascimento como fator de checagem | Crítico | P | **Sim** |
| P2 | Documento sempre no teclado numérico: passaporte e RG com "X" impossíveis | `keypadContentFor(Documento) → false` | Estrangeiro (há modo EN!) não consegue comprar | Teclado alfanumérico quando o tipo for Passaporte; RG com tecla "X" extra no numérico | Alto | P | **Sim** |
| P3 | Borda de foco Neutral400 #AFA89E (2,35:1) | `PassengerScreen` → `TotemInputField` | 1.4.11 foco ≥3:1 [5] | Foco com 3 dp em #0311CA + label azul; ou usar o default do componente | Alto | P | **Sim** |
| P4 | "Editar" e "Adicionar" como links de texto com cerca de 8 dp de padding | PassengerScreen | Alvo abaixo de 48 dp [10] | Botões secundários de 56–64 dp com ícone | Alto | P | **Sim** |
| P5 | Seguro: o SeguroCard já pergunta; depois vem um SeguroDialog forçado com "Incluir seguro" cheio e "Continuar sem seguro" contornado | `SeguroPassageiros.kt` | Upsell com recusa em vários passos e assimetria = dark pattern [arXiv 2603.03218] | Uma única escolha explícita no card: dois botões do mesmo peso, [Sim, incluir R$ X] e [Não, obrigado]. Remover o diálogo forçado | Alto | P | **Sim** |
| P6 | Não fica claro se o preço do seguro é por passageiro ou total | SeguroCard | Clareza de preço | "R$ 4,50 por passageiro · total R$ 9,00" | Médio | P | Sim |
| P7 | Contador "x/60" dentro do label do nome | PassengerScreen | Ruído | Remover; mostrar só perto do limite (>50) | Baixo | P | Não |
| P8 | Banner de erro em bodyMedium (15 sp) | PassengerScreen | Tamanho [6] | 18 sp, ícone ⚠, borda Error, rolar até o campo | Médio | P | Sim |
| P9 | Label de campo de 11 sp e erro de 13 sp | `TotemInputField.kt` | [6] | Label 18 sp, erro 16 sp com ícone | Alto | P | **Sim** (tokens) |
| P10 | Modal de documento guiado (85%) com TotemSelect do tipo | DocumentModal | ✔ Bom conceito | Ordenar os tipos por frequência (CPF, RG, CNH, Passaporte, Título) e usar CPF como padrão [12] | Baixo | P | Não |
| P11 | Formulário inline com vários passageiros em sequência | PassengerScreen | O wizard ajuda idosos [15] | Backlog: um passageiro por vez ("Passageiro 1 de 3") | Médio | G | Não |

### 5.4 Etapa 4: Pagamento (`feature/payment/`)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| G1 | **`OutlinedTextField` nativo no nome do contato** (KeyboardOptions) chama o IME do sistema | `PaymentScreen.kt ~930-960` | No totem, o IME do sistema aparece em cima da UI ou não aparece, e o usuário fica preso | Trocar por `TotemInputField` + `TotemKeypad` alfa, igual ao passageiro | Alto | P | **Sim** |
| G2 | **Pix com 30 min** (`PIX_TIMEOUT_SECONDS = 30*60`) | `PaymentViewModel.kt ~637` | Cliente que desiste deixa o totem preso com QR na tela por 30 min, e a fila não anda | 10 min de QR (5 se o backend permitir) e, após 2 min sem toque, o diálogo "Ainda está aí?" (C1). Ao expirar: "O tempo acabou. Nenhum valor foi cobrado." + Idle em 15 s | Alto | P | **Sim** |
| G3 | "Cancelar pagamento" com o mesmo visual de Voltar | `PaymentWaitingScreen` | C3 | Mesmo tratamento de C3. No Pix, confirmar: "Se você já pagou, aguarde. Cancelar mesmo assim?" | Alto | P | **Sim** |
| G4 | Cancelar no Pix só limpa o estado local, sem chamar cancelamento no backend (no cartão chama `fireAndForgetCancel`) | `PaymentViewModel.kt ~291-314` | Se o cliente pagar depois de cancelar, o dinheiro entra sem bilhete | Validar com o backend: cancelar a cobrança Pix ou manter o polling por alguns segundos depois do cancelamento | Alto | P | **Sim** (verificar) |
| G5 | Resumo com labels de 12 sp em caixa alta InkMuted | ResumoCard | [4][6] | 16–18 sp, #5F5A52, sentence case; total em 32 sp | Médio | P | Sim (tokens) |
| G6 | Hint dos métodos em 13 sp ("Maquininha ao lado do totem") | MethodSelector | Instrução crítica pequena | 18 sp; com ícone/seta indicando o lado físico da maquininha | Médio | P | Sim |
| G7 | O CPF do contato só é pré-preenchido se o titular usou CPF | PixSection | Fricção | Explicar o motivo ("CPF de quem paga, exigido pelo Pix") | Baixo | P | Não |
| G8 | Tela de espera: QR de 360 dp, timer "Expira em", valor, Lottie | `PaymentWaitingScreen` | ✔ Bom. NN/g: espera longa pede status explícito [13] | Adicionar uma instrução numerada: 1. Abra o app do banco 2. Toque em Pix › Ler QR Code 3. Aponte para este código. Texto ≥20 sp. O timer só muda de cor perto do fim, em #9A4A00/Error, nunca em laranja puro | Médio | P | Sim |
| G9 | Sucesso fica 3 s (`SUCCESS_HOLD_MS`) antes de imprimir | VM | OK | Manter; mostrar "Pagamento aprovado ✓" em 32 sp | Baixo | — | — |
| G10 | Cartão: pills Crédito/Débito, stepper de parcelas de 64 dp, banner de aviso (6,44:1) | CardSection | ✔ Bom | Mostrar o valor da parcela em destaque ("3x de R$ 120,00") | Baixo | P | Não |

### 5.5 Impressão (`feature/print/PrintScreen.kt`)

| # | Achado | Onde | Por quê | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|---|
| I1 | **FailedContent não tem auto-retorno**. Se o cliente for embora, o totem fica parado na tela de falha | `PrintScreen.kt ~102-124` | Kiosk deve sempre se recuperar sozinho [3] | Contagem de 60 s → Idle, mais o aviso C1 | Alto | P | **Sim** |
| I2 | **Módulo print sem `values-en`**: a tela final aparece em PT para quem escolheu EN | `feature/print/src/main/res/` (não existe values-en) | Consistência de idioma | Criar `values-en/strings.xml` | Médio | P | **Sim** |
| I3 | "Continuar comprando" na verdade volta ao Idle | `print_continue` | Rótulo enganoso | "Concluir" ou "Comprar outra passagem" | Baixo | P | Sim |
| I4 | Done: mensagem e contagem em InkMuted; 10 s para retirar o bilhete | `~34-69` | Contraste; 10 s é curto se a impressão de vários bilhetes atrasa | Contagem só começa após o último bilhete impresso (já é assim); 15 s; texto em Ink2; ilustração/seta apontando a saída da impressora | Médio | P | Sim |
| I5 | Printing: "Imprimindo bilhete 1 de 3…" com spinner | `~17-19` | ✔ Bom, progresso explícito [13] | Adicionar barra de progresso e "Não saia ainda" | Baixo | P | Não |
| I6 | Falha e sem impressora: destaque no envio por telefone, detalhe técnico oculto | `~71-124` | ✔ Bom | Exibir o número mascarado para onde foi enviado (`destino` está null) | Baixo | P | Não |

---

## 6. Inputs, seletores e teclados

### 6.1 Teclado alfanumérico (`core/designsystem/.../TotemKeypad.kt`)

O que está bom:
- Teclas de 72 dp.
- Caracteres em 32 sp.
- `ç` presente.
- Faixa de acentos.
- Busca insensível a acento.

Problemas:

| # | Achado | Onde | Recomendação | Sev. | Esf. | Sexta? |
|---|---|---|---|---|---|---|
| K1 | Faixa de acentos "áéíóúãõ" **sem â ê ô à** | `~322` | Faixa: `á à â ã é ê í ó ô õ ú ç`. Melhor ainda: long-press na vogal abre os acentos dela, mantendo a faixa para descoberta | Alto | P | **Sim** |
| K2 | Sem hífen e apóstrofo no modo letras | layout letras | Adicionar `-` e `'` ao lado do espaço | Alto | P | **Sim** |
| K3 | Shift só one-shot e só com o campo vazio; não capitaliza depois do espaço | `~126` | Nome: auto-capitalizar cada palavra (exceto "da/de/do/dos/e") e normalizar ao salvar. Ou exibir tudo em CAIXA ALTA no teclado e no campo, eliminando o shift (padrão comum em kiosk) | Médio | P | Sim |
| K4 | Borda azul em todas as teclas | `~456` | Tecla branca com borda #8F8A80 de 1 dp (3,43:1), sombra leve, pressionada em AccentTint. Azul só em Confirmar | Médio | P | Sim |
| K5 | "Concluído" só com ícone ✓ | `~520-539` | Botão com texto "OK" ou "Pronto", azul cheio, largura dupla | Médio | P | Sim |
| K6 | Backspace sem long-press e sem "Limpar" | — | Long-press apaga contínuo. Tecla "Limpar" separada do ⌫ por 1 tecla ou mais | Médio | P | Não |
| K7 | Layout QWERTY | — | A literatura é conflitante (QWERTY mais rápido em teclado pequeno; alfabético melhor para idosos sem prática) [ver Lacunas]. **Manter QWERTY** (familiar pelo celular) e não trocar sem teste com usuários | — | — | — |
| K8 | Header do teclado em InkMuted | header | Mostrar no topo o campo sendo editado, com o valor em 28 sp Ink ("Nome completo: ANTÔNIO S_") | Médio | P | Sim |

### 6.2 Teclado numérico
- Grade 3×3 + 0 + ⌫, Done em largura total. ✔ Bom padrão.
- Recomendações:
  - Máscara visível enquanto digita (`000.000.000-00`, `(00) 00000-0000`, `DD/MM/AAAA`).
  - Validar o dígito verificador do CPF ao completar 11 dígitos, com erro imediato.
  - Tecla `X` extra no RG (P2).
  - Para data de nascimento, manter o numérico com máscara. NN/g recomenda campo de texto e não seletor para valores muito variáveis, como data de nascimento [12].

### 6.3 Campos (`TotemInputField.kt`)
- Altura de 64 dp ✔.
- Label de 11 sp e erro de 13 sp ✘ (P9).
- Borda em repouso Hairline ✘ (1,27): usar #8F8A80.
- O foco precisa de 3 dp azul (P3).
- Campo preenchido válido ganha ✓ verde à direita: feedback positivo para quem tem pouca confiança.

### 6.4 Seletores
- **TotemSelect** (tipo de documento): ok. Garantir itens de 64 dp e o selecionado com ✓.
- **Steppers**: R1 (cômodo) e o de parcelas, que está ok.
- **Calendário**: T7.
- **Filtros**: T5/T6.

---

## 7. Acessibilidade, idioma, timeouts, erros, feedback

### Timeouts (resumo)

| Tela | Hoje | Recomendado |
|---|---|---|
| Etapas 1–4 | ∞ | 60 s sem toque, aviso de 20 s, Idle [3] |
| Pix aguardando | 30 min | QR de 10 min; aviso a cada 2 min sem toque; ao expirar, mensagem + Idle |
| Cartão | 120 s | OK |
| Print Done | 10 s | 15 s |
| Print Failed | ∞ | 60 s |
| Configurações (PIN) | — | 60 s, volta ao Idle |

### Idioma
- O toggle PT/EN no Idle é só exibição, não interativo. Tornar tocável já na home, com pills de 56 dp e bandeira (§4).
- `feature/print` não tem EN (I2).
- Revisar se nomes de documento e mensagens do backend aparecem em PT no modo EN.
- Passaporte precisa funcionar (P2), senão o modo EN é inútil para estrangeiros.

### Erros
- O padrão de erro precisa de três coisas:
  - ícone ⚠ + cor + texto de 16 sp ou mais (não só cor) [17]
  - mensagem em linguagem simples, com o que fazer agora [14]
  - rolagem até o campo com problema
- Erros de rede: "Sem conexão. Tentando de novo…" com retry automático. Nunca mostrar mensagem técnica (o print já faz isso certo).

### Feedback de pagamento e impressão
- A espera do Pix tem timer e valor ✔. Faltam instruções numeradas (G8) e confirmação de cancelamento (G3).
- Impressão: progresso "x de y" ✔. Faltam indicar fisicamente onde o bilhete sai e o auto-retorno na falha (I1).
- **Áudio** (backlog): bip curto em sucesso e erro, e uma frase falada opcional ("Pagamento aprovado, retire seu bilhete"). Ajuda idosos e quem lê pouco [15]. Se houver fala, ela deve ser interrompível e repetível [2].

### Acessibilidade física e tela
- Manter os CTAs principais (Avançar, Pagar) acima de cerca de 38 cm e abaixo de 122 cm do chão (15–48 in, alcance ADA) [1]. Validar a altura do totem instalado; em tela retrato de 1280 dp, o topo pode passar de 1,22 m.
- Tela legível de 40 in (≈1 m) de altura para cadeirantes [6].
- Brilho: pedir ao fornecedor tela de ≥700 nits, se houver sol indireto, e película anti-reflexo [ViewSonic/Advantech]. O contraste no software (§3) é a parte que dá para controlar agora.

### Privacidade
- P1 (lookup CPF) e C1 (timeout) são os dois pontos de LGPD.
- Também: depois de concluir, garantir que nenhum ViewModel retém dados ao voltar ao Idle (testar Voltar do sistema; a barra está oculta, ok).

---

## 8. Fluxo ônibus (prioridade menor, desabilitado na sexta)

| # | Achado | Onde | Recomendação | Sev. | Esf. |
|---|---|---|---|---|---|
| B1 | Card ônibus #E95408 com texto branco: 3,66:1, só o título grande passa; descrição de 21 sp regular reprova | `ModalidadeCard.kt` | Fundo #C2410C (branco 5,18) ou BusCardInk #B93B04 (5,69) | Alto | P |
| B2 | Mesmos verde #22C55E e cinza #9CA3AF no mapa de poltronas | `BusSeatsScreen ~195-198` | Mesma tabela de estados de §3.2 | Alto | P |
| B3 | Zebra nos cards de viagem | `BusTripsScreen ~204` | Igual a T1 | Médio | P |
| B4 | HighlightInk sobre HighlightTint (5,55, passa AA) | `BusSearchScreen ~270` | OK; só não usar #FF9100 como texto | Baixo | — |
| B5 | Timer muda para WarningDark abaixo de 120 s | `BusPaymentScreen` | ✔ Bom padrão. Somar o diálogo de inatividade (C1) | Baixo | — |
| B6 | Envio por e-mail e telefone (`bus_print_done_message`) | strings bus | Se e-mail for obrigatório, oferecer teclado com "@", ".com" e ".com.br" como teclas | Médio | P |
| B7 | Todos os itens de chrome (C1–C11) e teclado (K1–K8) valem igualmente | — | Corrigir no designsystem uma vez só | — | — |

---

## 9. Checklist pré-produção (sexta) × backlog

### Obrigatório antes de sexta
- [ ] C1: timeout global de inatividade + "Ainda está aí?" (20 s)
- [ ] P1: lookup de CPF mascarado / sem preencher celular e nascimento
- [ ] G1: remover o `OutlinedTextField` nativo do pagamento
- [ ] G2: Pix de 30 min → 10 min + aviso de inatividade
- [ ] G4: confirmar com o backend o que acontece se o Pix for pago depois do cancelamento
- [ ] C2/C3/G3: confirmar Cancelar e Início; Cancelar visualmente distinto de Voltar
- [ ] C5/C7/tagline: eliminar texto laranja e texto branco sobre laranja
- [ ] C8 + tokens: InkMuted → #5F5A52; InkSoft fora de texto; outline de controles #8F8A80
- [ ] C10/P9: piso de 16 sp (labels 18 sp) nos tokens de tipografia
- [ ] P2: passaporte alfanumérico; RG com X
- [ ] K1/K2: â ê ô à, hífen e apóstrofo
- [ ] P3/P4: foco visível; Editar/Adicionar como botões de 56 dp ou mais
- [ ] P5: seguro com escolha simétrica, sem diálogo forçado
- [ ] R1/R2/R3: steppers de 64 dp, total parcial, estados de assento com ícone
- [ ] T1/T2: remover a zebra; "a partir de R$ X por pessoa"
- [ ] Idle: esconder a engrenagem; nome do porto legível; tagline honesta; botão "Começar" real (opção A)
- [ ] I1/I2: auto-retorno na falha de impressão; strings EN do print

### Logo após o lançamento (próximas 2 semanas)
- C9/R8: CTA desabilitado que explica o motivo
- T7: faixa de datas rápidas + calendário maior
- T6: filtro aplica no toque
- K3–K6, K8: capitalização, teclado neutro, OK com texto, limpar, preview do campo
- G8: instruções numeradas do Pix
- Attract loop (§4.3)
- C4: botões de chrome de 64 dp com rótulo

### Backlog
- Opção B ou C da home
- P11: um passageiro por tela (wizard)
- Áudio/voz interrompível [2]
- Fonte embutida (Inter / Atkinson Hyperlegible)
- Teste de usabilidade com 5 usuários reais no porto (idosos incluídos) antes de liberar o ônibus
- Ônibus: B1–B6

---

## 10. Referências

[1] US Access Board — Guide to the ADA Standards, Ch. 3 Operable Parts (alcance 15–48 in; operável com uma mão). https://www.access-board.gov/ada/guides/chapter-3-operable-parts/
[2] ETSI EN 301 549, cl. 5.1 Closed functionality (fala interrompível e repetível; uso sem tecnologia assistiva). https://www.etsi.org/deliver/etsi_en/301500_301599/301549/01.01.01_60/en_301549v010101p.pdf · https://accessible.canada.ca/node/380
[3] W3C — Understanding WCAG 2.2 SC 2.2.1 Timing Adjustable (aviso + 20 s; exemplo de kiosk). https://www.w3.org/WAI/WCAG22/Understanding/timing-adjustable.html
[4] W3C — Understanding SC 1.4.3 Contrast (Minimum) (4,5:1 / 3:1; 7:1 AAA ≈ visão 20/80). https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html
[5] W3C — Understanding SC 1.4.11 Non-text Contrast (3:1 para bordas e estados). https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html
[6] Vispero/TPGi — Creating a usable kiosk experience for customers with disabilities (texto ≥3/16 in ≈ 4,8 mm; visível a 40 in). https://vispero.com/resources/creating-a-usable-kiosk-experience-for-customers-with-disabilities/
[7] W3C — Understanding SC 2.5.5 Target Size (Enhanced) (44×44 px). https://www.w3.org/WAI/WCAG22/Understanding/target-size-enhanced.html
[8] W3C — Understanding SC 2.5.8 Target Size (Minimum) (24×24 px). https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum.html
[9] Nielsen Norman Group — Touch Targets on Touchscreens (1×1 cm; dedo de 1,6–2 cm). https://www.nngroup.com/articles/touch-target-size/
[10] Google — Android Accessibility Help: Touch target size (48×48 dp, 8 dp de espaço). https://support.google.com/accessibility/android/answer/7101858
[11] Steven Hoober — Design for Fingers and Thumbs Instead of Touch, UXmatters, 2013 (bordas e cantos menos precisos). https://www.uxmatters.com/mt/archives/2013/11/design-for-fingers-and-thumbs-instead-of-touch.php
[12] Nielsen Norman Group — Design Guidelines for Input Steppers. https://www.nngroup.com/articles/input-steppers/
[13] Nielsen Norman Group — Preventing User Errors: Avoiding Unconscious Slips; Visibility of System Status. https://www.nngroup.com/articles/slips/ · https://www.nngroup.com/articles/visibility-system-status/
[14] Nielsen Norman Group — Lower-Literacy Users: Writing for a Broad Consumer Audience (6º ano; 46% → 82%). https://www.nngroup.com/articles/writing-for-lower-literacy-users/
[15] Sengpiel, M. (2016). Teach or Design? How Older Adults' Use of Ticket Vending Machines Could Be More Effective. ACM TACCESS 9(1). https://research.uni-luebeck.de/en/publications/teach-or-design-how-older-adults-use-of-ticket-vending-machines-c/ · Lu & Yueh (2015), máquinas do metrô de Taipei: https://doaj.org/article/3a2a9c64543840a49a416a679620c74c
[16] UK DfT / Transport Scotland — Design Standards for Accessible Railway Stations, seção N2 (máquinas de bilhete). https://www.gov.uk/government/publications/accessible-railway-stations-design-standards
[17] Vision Australia — Creating accessible digital colour palettes (60-30-10). https://visionaustralia.org/business-consulting/digital-access/Creating-accessible-digital-colour-palettes-60-30-10-design-rule
[18] Material Design 3 — Color roles. https://m3.material.io/styles/color/roles
[19] Padrão Digital de Governo — Design System gov.br 4.0; Auditoria TCU (1.4.3, 1.4.6, 1.4.11). https://www.serpro.gov.br/menu/noticias/noticias-2024/design-system-4.0 · https://www.gov.br/governodigital/pt-br/plataformas-e-servicos-digitais/auditoria-de-acessibilidade-digital-tcu/respostas-da-sessao-2-2013-design-e-desenvolvimento.pdf
[20] Banco Central do Brasil — Regulamento Pix: Manual de Padrões para Iniciação; Requisitos Mínimos para a Experiência do Usuário. https://www.bcb.gov.br/content/estabilidadefinanceira/pix/Regulamento_Pix/II_ManualdePadroesparaIniciacaodoPix.pdf
[arXiv 2603.03218] Auditoria de dark patterns em kiosk de autoatendimento (upsell com recusa em vários passos). https://arxiv.org/pdf/2603.03218
[ViewSonic/Advantech] Brilho de telas de kiosk (350–450 nits indoor; ≤500 nits insuficiente ao sol). https://www.viewsonic.com/library/tech/buyers-guides/self-check-in-kiosk-display-healthcare/ · https://www.advantech.com/en-sg/resources/case-study/enhanced-visibility-display-for-outdoor-parking-payment-kiosks

**Lacunas declaradas:**
- Não há estudo definitivo sobre QWERTY × alfabético para idosos em kiosk. Os resultados são conflitantes: SAE 1991 (https://saemobilus.sae.org/content/912796) × Univ. Illinois (https://experts.illinois.edu/en/publications/text-entry-on-a-virtual-keyboard-evaluating-shape-and-experience-/).
- Valores de ISO 9241-410, IATA CUSS e o prazo padrão do QR Pix dinâmico não foram verificados e não foram usados como base.
