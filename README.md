# Cronómetro de Cubos

Cronómetro de desktop (Java 21 + JavaFX 21) para as modalidades oficiais da WCA (e o FTO).

Desenvolvido por **LPF** (Cubing LPF), 2026. Projeto de código aberto com a [licença MIT](LICENSE).

## Instalar

Na página [Releases](https://github.com/LuisPauloVFernandes/cronometro-cubos/releases) estão os
instaladores. **Não é preciso ter Java instalado** (vai incluído).

| Sistema | Ficheiro |
|---|---|
| Windows | `Cronometro.de.Cubos-<versão>.exe` — instalador (não precisa de administrador; cria atalhos no menu Iniciar e no ambiente de trabalho) |
| Windows | `CronometroCubos-<versão>-windows-portatil.zip` — descompactar e abrir `Cronómetro de Cubos.exe` |
| Ubuntu, Debian, Mint | `cronometro-cubos_<versão>_amd64.deb` — `sudo apt install ./cronometro-cubos_*.deb` |
| Fedora, openSUSE | `cronometro-cubos-<versão>-1.x86_64.rpm` — `sudo dnf install ./cronometro-cubos-*.rpm` |
| Linux (qualquer) | `CronometroCubos-<versão>-linux-portatil.tar.gz` — descompactar e abrir `Cronometro de Cubos/bin/Cronometro de Cubos` |

Os instaladores são construídos automaticamente pelo GitHub (`.github/workflows/instaladores.yml`) quando
se publica uma versão nova com uma etiqueta: `git tag v0.1.0` e `git push origin v0.1.0`.

Para construir à mão (JDK 25 ou mais recente, com o `jpackage`):

- Windows: `powershell -File packaging\windows.ps1` (versão portátil) ou `-Type exe` (precisa do WiX Toolset).
- Linux: `packaging/linux.sh` (versão portátil), `deb` (precisa do `fakeroot`) ou `rpm` (precisa do `rpmbuild`).

O resultado fica em `target/instaladores`. Os ícones (`packaging/icon.ico` e `icon.png`) geram-se a partir
do desenho da app com a classe `IconExport`.

## Desenvolver

**Requisitos:** Java 21 ou mais recente (JDK) e Maven. O JavaFX é descarregado pelo Maven.

## Modalidades

As 17 modalidades WCA: 2x2, 3x3, 4x4, 5x5, 6x6, 7x7, 3x3 Uma mão, 3x3 Às cegas, 3x3 Menos movimentos,
3x3 Multi-cegas, 4x4 Às cegas, 5x5 Às cegas, Clock, Megaminx, Pyraminx, Skewb e Square-1, mais o FTO.

- **Às cegas (3BLD, 4BLD, 5BLD)**: sem inspeção (a memorização conta no tempo). O scramble acaba com
  uma orientação aleatória do cubo, como a WCA: Rw/Fw/Uw no 3x3, rotações x/z/y no 4x4 e 3Rw/3Fw/3Uw no 5x5.
- **Multi-cegas**: escolhe-se o número de cubos ("Cubos:") e geram-se esses scrambles de 3BLD; "Cubo 1
  de N" escolhe qual se vê (texto, planificação e 3D) e ⧉ copia todos para imprimir. Limite de 10 min por
  cubo, até 60 min (o cronómetro pára sozinho). No fim indica-se quantos ficaram resolvidos; o resultado
  é "resolvidos/tentados tempo" (ex.: 9/10 58:23), com pontos = resolvidos − não resolvidos. É DNF com
  menos de 2 resolvidos ou pontos negativos. Ordena-se por pontos e depois pelo tempo; só há o melhor
  resultado (a WCA não faz médias no Multi-cegas).
- **Menos movimentos (FMC)**: o scramble começa e acaba em R' U' F, como na WCA, e fica à vista durante
  a tentativa. O espaço começa uma contagem decrescente de 60 minutos; Enter termina (ou acaba o tempo)
  e escreve-se a solução, que é verificada com o scramble e contada: faces e largas valem 1 movimento,
  rotações x/y/z valem 0, e as voltas do meio (M, E, S) não são aceites. Se não resolver o cubo, ou
  passar dos 80 movimentos, fica DNF. O resultado é o número de movimentos; a mo3 é a média de 3 da WCA
  (ex.: 28.33). Em "Adicionar resultado..." pode escrever-se o número de movimentos ou a solução.

## Executar

```powershell
mvn javafx:run
```

Testes: `mvn test`

Ao abrir aparece, durante cerca de 3 segundos, a janela de apresentação nas cores escuras da app, com o
logo **Cubing LPF** em branco (só o quadrado vermelho mantém a cor; `logo-horizontal.svg` nos recursos,
e há também `logo.svg`, com o ícone por cima do texto) e "Desenvolvido por LPF · 2026 — Projeto de
código aberto". Enquanto está à vista, preparam-se as tabelas do solver do puzzle escolhido, para o
primeiro scramble sair logo; as dos outros puzzles preparam-se depois, em segundo plano.

## Como usar

O menu **Ajuda** (ou a tecla **F1**) abre o manual de funcionamento completo, com capítulos e procura.
O texto está em `src/main/resources/pt/cubos/cronometro/manual.txt` (marcação simples: `# capítulo`,
`## secção`, `- item`, `**negrito**`).

- **Espaço** (com inspeção): carregar e largar inicia os 15 s de inspeção. Mantenha o espaço premido até o tempo ficar **verde** e largue para começar. Qualquer tecla pára.
  - Começar depois dos 15 s → +2; depois dos 17 s → DNF (automático).
- **Sem inspeção**: segure o espaço até ficar verde e largue.
- **Esc** cancela a inspeção.
- Botões **OK / +2 / DNF / Apagar** atuam no último tempo; clique direito na lista atua em qualquer tempo
  (penalização, copiar scramble, comentário, apagar).
- **Opções**: ligar/desligar a inspeção e os sons, e exportar CSV.
- **Stackmat**: escolher no menu a entrada de áudio onde o Stackmat está ligado (cabo de 3,5 mm para a
  entrada de microfone ou de linha). O Stackmat passa a iniciar e parar o tempo; o espaço só inicia a
  inspeção (o +2/DNF conta até o Stackmat arrancar) e o Esc cancela-a. O tempo fica verde quando o
  Stackmat está pronto e vermelho com as mãos pousadas. O botão mostra "ligado" quando recebe sinal.
  Funciona com as gerações 2 a 5 (com centésimos ou milésimos) e com qualquer polaridade do cabo.
- **Sons**: avisos na inspeção aos 8 s (um bip), 12 s (dois bips), 15 s (+2) e 17 s (DNF).
- **Adicionar tempo...**: regista um tempo feito noutro cronómetro (ex.: Stackmat) — `12.34`, `1:02.34`,
  `1234`; acabar em `+` para +2 ou escrever `DNF`. No Multi-cegas escreve-se `9/10 58:23`; no FMC, os
  movimentos (`28`), a solução ou `DNF`.
- **Sessões**: cada puzzle tem as suas sessões; "Nova" começa outra, e as anteriores ficam guardadas.
  As estatísticas e a lista mostram a sessão escolhida.
- **Recordes pessoais**: quando um solve bate o melhor single, mo3, ao5, ao12 ou ao100 do puzzle
  (em todas as sessões), aparece o aviso por baixo do tempo.
- **Histórico**: gráfico da evolução (tempos, ao5, ao12, ao100), histograma, estatísticas completas
  (mediana, desvio padrão, pior, ao50, ao1000...) e resumo em texto para copiar.
- **Coleção**: catálogo dos seus cubos — **Nome do cubo | Secção | Mecanismo | Inventor | Ano**, à
  maneira do museu do TwistyPuzzles — com os solves, o melhor tempo (e a data em que foi feito) e a média de cada cubo. A **secção**
  tem dois níveis (ex.: "NxNxN › 3x3x3", "Seis faces › Cuboide", "Oito faces › Octaedro"); o
  **mecanismo** diz como o puzzle funciona (ex.: "3x3x3", "Megaminx", "2x2x4") e, quando há, que
  cronómetro/scramble usar (um Mirror Cube, por exemplo, tem mecanismo 3x3x3). Ambos têm sugestões
  mas aceitam texto livre. Procura em todas as colunas, filtro por secção e ordenação por qualquer
  coluna (clicar no cabeçalho). "Duplicar" cria um cubo a partir de outro (útil
  para muitos cubos da mesma categoria) e "Usar no cronómetro" passa para esse cubo. No painel lateral
  escolhe-se o cubo com que se está a resolver; fica registado em cada tempo.

## Reconstrução dos solves

Clique direito num tempo → **Reconstrução...**: escreve-se a solução que se fez e a app verifica se
resolve o cubo, conta os movimentos em **HTM, QTM, STM e ETM** e calcula o **TPS** (voltas por segundo,
em STM). O 3D mostra o cubo nesse ponto e **▶ Ver** reproduz a solução a partir do cubo baralhado.
Os tempos com reconstrução têm ↻ na lista, o resumo vai no tooltip, e o Histórico mostra os movimentos
e o TPS médios. Funciona em todos os puzzles menos Square-1 e Clock (e não no FMC nem no Multi-cegas,
que têm o seu próprio resultado).

Nos cubos aceita-se a notação completa (como no alg.cubing.net): `R`, `R'`, `R2`, `Rw`, `3Rw`, `r`,
`2R` (camada interior), `M`/`E`/`S`, `x`/`y`/`z`, grupos com repetição `(R U R' U')3`, comutadores
`[R, U]`, conjugados `[F: [R, U]]`, inversas de grupos `[R, U]'` e comentários `// ...` e `/* ... */`.
"Simplificar" junta movimentos seguidos da mesma camada (`R R` → `R2`, `R L R'` → `L`).

No **FMC** a solução também aceita esta notação (sem M/E/S, proibidos pela WCA). O diálogo mostra as
quatro métricas e tem "Simplificar" e "Copiar scramble inverso" (para a técnica NISS).

## Modos de treino

Ao lado do puzzle há uma lista de modos (só aparece nos puzzles que têm treino). Cada modo tem as suas
sessões, estatísticas e recordes, separados dos tempos oficiais.

| Puzzle | Modos |
|---|---|
| 3x3 (e OH) | Cruz fácil (2–4 movimentos), F2L (cruz feita), Último par + LL, Última camada, ZBLL/COLL, OCLL, PLL, Esquinas da LL, Arestas da LL, <R, U>, <L, U>, <R, U, F> |
| 3x3 e 3BLD | Só esquinas, Só arestas |
| 2x2 | <R, U> |
| Square-1 | Forma de cubo |

**Destaque da etapa**: nos modos Cruz fácil, F2L, LL, ZBLL, OCLL, PLL, Esquinas/Arestas da LL, Só
esquinas e Só arestas, as peças que não interessam ficam a cinzento na planificação e no 3D (na Cruz
só se veem as arestas de baixo e os centros; na PLL a F2L fica cinzenta; no OCLL só as cores de cima).
Desliga-se em Opções → "Destacar a etapa nos treinos".

Os modos de peças (LL, PLL, F2L...) são de estado aleatório: gera-se um cubo só com essas peças
baralhadas e o scramble é o inverso de uma solução de Kociemba. Os modos <R, U>, <L, U> e <R, U, F>
são 25 movimentos aleatórios desse subgrupo (15 no 2x2).

## Scrambles

| Puzzle | Tipo |
|---|---|
| 2x2, 3x3 (normal, OH, BLD, Multi-cegas, FMC), 4x4 e 4BLD, Pyraminx, Skewb, Square-1, Clock | Estado aleatório, como a WCA |
| 5x5 e 5BLD, 6x6, 7x7, Megaminx | Movimentos aleatórios, como a WCA |
| FTO | Estado aleatório (cerca de 34 movimentos: U, F, R, L, D, B, BR, BL e as inversas); o modo "Movimentos aleatórios" dá 30 movimentos, como o "random move" do csTimer. Cores e planificação como no csTimer |

Solvers usados para os de estado aleatório:

- **3x3**: duas fases de Kociemba.
- **2x2, Pyraminx, Skewb**: ótimo, por encontro a meio caminho.
- **Square-1**: forma de cubo e depois peças (com a paridade tratada).
- **FTO**: 4 fases com os subgrupos ⟨U,R,L,D,B⟩ → ⟨U,R,L,D⟩ → ⟨R,L,D,B⟩ → resolvido; tabelas exatas nas fases 1, 2 e 4 e IDA* na 3 (solver próprio, cerca de 0,35 s).
- **4x4**: redução em 4 fases — centros R/L; centros F/B + orientação das arestas + paridade OLL;
  centros + emparelhamento das arestas + paridade PLL (pesquisa em feixe e IDA*); 3x3 com Kociemba.
  Os scrambles têm cerca de 55 movimentos (os da WCA rondam 40–47) e demoram cerca de 1,5 s a gerar,
  em segundo plano.

**Passo a passo:** os movimentos do scramble ficam claros quando já foram feitos, o atual a laranja e os que faltam a cinzento. Os botões ⏮ ◀ ▶ ⏭ (ou as teclas ← → Home End, com o cronómetro parado) avançam e recuam, e clicar num movimento salta para lá. A planificação e o 3D mostram o puzzle nesse ponto, e ao avançar o 3D anima o movimento — útil para baralhar o cubo a acompanhar.

Ao lado da planificação aparece o puzzle em **3D** (todos os puzzles: cubos, Pyraminx, Skewb, Megaminx, FTO, Square-1 e Clock): arrastar com o
rato roda-o, duplo clique repõe a vista, **▶** anima o scramble a partir do puzzle resolvido e **⤢** abre
uma janela maior. Em Opções → "Desenho do scramble" escolhe-se planificação, 3D ou os dois; em
"Velocidade da animação 3D", de 0,25× a 4×; em "Cores dos cubos", o esquema ocidental (o da WCA) ou o
japonês (azul oposto ao branco); e "Gravar imagem do scramble..." grava a planificação e o 3D em PNG.

Por baixo do cronómetro aparece o desenho do puzzle depois do scramble (planificação; no Square-1 as
camadas de cima e de baixo, esta vista de baixo; no Clock a frente e o verso).

## Dados

Os tempos ficam em `%USERPROFILE%\.cronometro-cubos\tempos.tsv` (um ficheiro para todos os puzzles) e a
coleção em `colecao.tsv`, na mesma pasta.
"Exportar CSV" grava os tempos do puzzle atual num ficheiro que abre no Excel.

## Estrutura

| Pacote | Conteúdo |
|---|---|
| `model` | `Solve`, `Puzzle`, `Penalty`, `TimeFormat` |
| `timer` | `TimerEngine` — máquina de estados (inspeção, segurar, contar) |
| `scramble` | `Scrambler`, `TwoPhaseSolver` (Kociemba), `MitmSolver` (2x2/Pyraminx/Skewb), `Square1Solver`, `FourSolver` (4x4) |
| `puzzle` | `StickerPuzzle` — motor geométrico (autocolantes, movimentos, planificação); `Square1`, `Clock`; `FewestMoves` — verificação e contagem das soluções do FMC; `Alg` — leitura e transformação de algoritmos (comutadores, inverter, espelhar, simplificar, métricas); `Reconstruction` — verificação, movimentos e TPS |
| `ui` | `ScrambleView` — desenho do scramble; `EventDialogs` — resultado do FMC e do Multi-cegas; `ReconstructionDialog`; `StageMask` — destaque da etapa nos treinos |
| `stats` | `Stats` — single, mo3, ao5/ao12/ao100 (aparadas WCA) |
| `storage` | `SolveStore` — leitura/gravação TSV e exportação CSV |

## Licença

Código aberto com a [licença MIT](LICENSE): pode usar, copiar, modificar e distribuir à vontade, desde que
mantenha o aviso de direitos de autor ("Copyright (c) 2026 LPF") e o texto da licença. O software é
fornecido "tal como está", sem garantias.
