# Golemmancy — Definição do projeto

> Documento principal do projeto: **o que o mod é, para quem, como funciona e em que pé está.**
> Os detalhes de cada sistema ficam no [`PLANO.md`](PLANO.md); as perguntas em aberto, no [`DUVIDAS.md`](DUVIDAS.md).
> Mapa de todos os documentos: seção 15.

---

## 1. Em uma frase

**Golemmancy** é um mod de **Minecraft 1.21.1 (NeoForge)** em que **golems modulares** fazem toda a logística da base: o jogador monta, equipa e dá ordens a golems de vários materiais, constrói **linhas de produção** com estruturas multibloco, **pesquisa** novas tecnologias e caminha até o objetivo final, **construir e derrotar a Golem Mãe**.

## 2. Identidade

| Campo | Valor |
|---|---|
| Nome | Golemmancy (id do mod: `golemmancy`) |
| Jogo | Minecraft **1.21.1** |
| Carregador | **NeoForge** 21.1.x · Java 21 |
| Idioma do projeto | Português (BR); o jogo tem traduções `pt_br` e `en_us` |
| Repositório | GitHub, ramo `main` |
| Começo | 2026-12-02 |
| Papéis | **O autor** decide o design (mecânicas, equilíbrio, visual) e testa no jogo. **O agente (Claude)** escreve todo o código, os testes e a documentação, e leva as decisões de design ao autor. Detalhes em [`AGENTS.md`](../AGENTS.md). |

## 3. Visão

- **Fantasia do jogador:** ser o "mancer" de uma oficina viva. No começo você desperta um espantalho de palha que leva trigo de um baú a outro. No fim, você comanda uma fábrica inteira de golems que mineram, plantam, cozinham, pesquisam, **fabricam outros golems** e lutam.
- **Fábrica no estilo Satisfactory:** o foco é a **variedade de linhas de produção e de máquinas**. Cada estrutura de crafting tem uma **receita designada**. Upgrades existem, mas não são o centro.
- **Golems são a logística.** O mod não tem canos, esteiras nem funis próprios: quem leva, busca, abastece e opera são os golems. Melhorar uma linha é melhorar os golems dela (quantos são, velocidade, carga por viagem, distância e energia).
- **A base produz a própria força de trabalho:** as linhas fabricam as peças e os corpos dos próximos golems.
- **Progressão por pesquisa:** cada tecnologia é um projeto que pede amostras entregues pelos golems, numa árvore que leva até a Golem Mãe.

## 4. Pilares (as regras que decidem empates)

1. **Golems são a logística.** Todo transporte e toda interação passam por eles. Só golems abastecem as estruturas do mod. Há duas exceções:
   - as engrenagens compatíveis com o Create levam rotação até os carregadores;
   - a interface de armazenamento mexe sozinha nos inventários encostados nela.
2. **Especialização.** Cada material tem uma especialidade. Nenhum golem faz tudo bem; uma base boa precisa de vários tipos.
3. **Modularidade visível.** Toda peça equipada aparece no corpo do golem.
4. **Simples sempre disponível.** Todo sistema tem um modo simples que nunca some e nunca exige upgrade. O modo complexo é um extra.
5. **Cheio = parar e esperar.** Nada é derramado nem derrubado no chão para o golem continuar trabalhando.
6. **Desempenho em primeiro lugar.** O mundo vai ter muitos golems ao mesmo tempo. Cada golem precisa ser barato para o servidor e para a tela (seção 10).
7. **Definido por dados.** Estruturas, listas de plantas e outros conteúdos vêm de arquivos de dados, para modpacks e o KubeJS poderem mudar (seção 11).
8. **Visual no estilo do Minecraft.** O corpo dos golems usa a textura do bloco do material (combina com pacotes de textura); o resto é pixel art próprio no estilo do jogo (seção 9).

## 5. O que o mod é, e o que não é

| É | Não é |
|---|---|
| Automação **com personagens**: dá para ver cada golem andando e trabalhando | Automação invisível, com canos e cabos |
| Estruturas **multibloco**, uma de cada tipo, que melhoram com upgrades | Máquinas de um bloco com versões pequena, média e grande |
| Armazenamento **fácil de acessar** (prateleiras com busca, interface com pedidos e crafting) | Teletransporte de itens: os golems de lã buscam e trazem de verdade |
| Combate **estratégico com um pequeno exército** de golems (portal dimensional, Golem Mãe) | Ondas de defesa da base (a ideia antiga foi trocada pelo portal) |
| Compatível com **qualquer inventário** de outros mods | Dependente de outros mods: o Golemmancy funciona sozinho |

## 6. Como se joga (o ciclo principal)

1. **Despertar:** coloca-se o **chapéu de palha** sobre dois fardos de feno (Palha) ou consome-se um **Coração de Despertar** (item caro) sobre dois blocos empilhados de troncos, lã ou terracota. Na **Montadora de Golems**, todos os materiais saem muito mais baratos e podem receber buffs.
2. **Equipar:** agachado + clique com a mão vazia abre a **tela de peças**. As peças vão nos encaixes (cabeça, braços, pernas, coração).
3. **Dar ordens com a Batuta:** seleciona-se o golem e marcam-se, por modo:
   - pontos de coleta (azul) e de entrega (laranja);
   - filtros;
   - uma área;
   - a rede de armazenamento ou a altura de voo.
4. **O golem trabalha sozinho:** transporta, planta, derruba árvores, opera uma estrutura. Quando algo enche, ele para e espera.
5. **Encadear:** a saída de um golem é a entrada de outro. Assim nascem as **linhas de produção**.
6. **Pesquisar e avançar de era:** as linhas produzem amostras para a pesquisa, que libera materiais, peças e estruturas novas.
7. **Fim de jogo:** abastecer o montador da **Golem Mãe** com uma entrada de cada linha e vencê-la com um exército limitado.

## 7. Os sistemas (resumo)

Cada linha aponta para a seção do [`PLANO.md`](PLANO.md) com os detalhes.

| Sistema | Resumo | Plano |
|---|---|---|
| **Golems e materiais** | 7 materiais: palha, madeira, argila, cobre, pedra, ferro e lã. O material define a vida, a carga, os encaixes e o cérebro máximo | §3 |
| **Peças** | Cabeça = cérebro; braços = ferramenta (um par igual; dois encaixes nos golems de combate, ainda não feito); pernas = movimento; coração = inventário, armadura, energia | §3.2–3.5 |
| **Cérebros** | Chapéu de palha (um passo), cérebro simples (vários passos), cérebro avançado (programação). O cérebro também limita o tamanho da área | §3.3 |
| **Ordens e logística** | Batuta com modos, pontos de coleta e entrega, filtros, distribuição entre vários pontos, caminhos, coleta do chão, copiar e colar, programação avançada | §4 |
| **Receitas no mundo** | Habitats (ex.: farm de borboletas) e processamento de bloco (martelo, peneira) | §5 |
| **Animais** | Reproduzir, ordenhar, tosquiar e abater numa área, com condições | §6 |
| **Plantação e árvores** | Plantador (colhe, replanta, ara, planta mudas) e Machado (derruba a árvore inteira) | §7 |
| **Estruturas** | Multiblocos por arquivo de dados, portos de golem, operador obrigatório, receita designada. Inclui o Fornão, as mineradoras, as bombas, o portal e outras | §8 |
| **Armazenamento** | Prateleiras, Interface (pedidos, crafting, fila), Conectores e golems de lã | §8.6 |
| **Energia** | A corda é a energia dos golems. Gerador com um golem correndo na roda, carregadores, upgrades de estrutura | §9 |
| **Golem Mãe** | O objetivo final: montador por estágios e uma luta só com golems | §10 |
| **Pesquisa e eras** | Árvore de pesquisa num livro, ramos por material, 6 eras + o fim | §11 |

## 8. Progressão (eras)

| Era | Golem novo | Marco |
|---|---|---|
| 1. Despertar | Palha | Chapéu, cesto, Batuta, plantador, bancada simples de pesquisa |
| 2. Colheita | Madeira + Lã | Machado, animais, peneira e martelo, borboletas, **armazenamento** |
| 3. Oficina | Argila | Fornão, mesa avançada, montadora, cérebros, gerador |
| 4. Corrente | Cobre | Engrenagens, upgrades de energia e líquidos, bombas, eletrificador |
| 5. Profundezas | Pedra | Mineradoras, bomba de lava, farm aquática, transporte distante |
| 6. Indústria | Ferro | Mineradora avançada + Nether, portal, combate, cérebro avançado |
| Fim | — | Montador da Golem Mãe |

A ordem das eras ainda está sendo ajustada (D87). Tabela completa no `PLANO.md` §11.2.

## 9. Direção visual

### 9.1 Reforma visual (decidida em 2026-12-26) ✅

O autor decidiu refazer todas as artes e modelos. As regras abaixo valem para tudo o que for refeito; o que existe hoje (seção 9.2) é provisório.

| Decisão | Como fica |
|---|---|
| **Texturas: misto** | O **corpo de cada golem usa a textura do bloco do material**: fardo de feno, tora, terracota, cobre, pedra, ferro, lã. Assim combina com pacotes de textura. **Rostos, detalhes, peças, ícones dos itens e blocos do mod** são **pixel art próprio 16×16 no estilo do Minecraft**: paleta parecida com a do jogo, **1 pixel da textura = 1 pixel do modelo**, contorno e luz padronizados (luz de cima à esquerda) |
| **Golems: modelo de criatura** | Como os mobs do Minecraft: modelo de partes (cabeça, tronco, braços, pernas) com UV certa, feito no Blockbench, animado por código (leve com centenas de golems). As peças continuam aparecendo no corpo. **Rosto: só dois olhos simples, sem boca nem expressão** |
| **Estruturas: o agente propõe, o autor aprova** | Para cada uma das 31 estruturas, o agente propõe a forma e o modelo montado com prévias renderizadas; o autor aprova ou pede ajustes |
| **Ordem: piloto primeiro** | Primeiro o **golem de palha completo** (modelo, textura, chapéu e 2 peças) e ~6 ícones de item como amostra. Só depois de aprovado no jogo vêm as levas (golems e peças, ícones, blocos, estruturas) |

**Ferramentas e reprodutibilidade:**
- Blockbench com o plugin **Blockbench MCP** (o agente cria e ajusta os modelos direto no Blockbench).
- Os scripts que geram texturas e modelos ficam versionados em [`art/`](../art/README.md), com ferramentas de prévia. Nada de arte sem fonte.
- **Piloto** 🔨 aprovado pelo autor (com a regra de só olhos simples): golem de palha, chapéu, cesto, plantador e 6 ícones. O corpo novo tem 58 faces (antes 114).
- **Leva 2** 🔨 (aguardando avaliação no jogo): os outros 6 golems no padrão novo, cada um com um detalhe próprio (madeira: broto, galhinho e nó; argila: friso entalhado; cobre: antena, mostrador e rebites; pedra: punhos e musgo; ferro: máquina a vapor com peito de caldeira, fogo na grade, chaminés e antebraços grossos; lã: aro dourado e gôndola de vime). O corpo **copia o bloco de origem** (✅ decidido 26/12; o cobre não oxida). Os corpos têm cerca de metade das faces de antes (ex.: madeira 126→57, ferro 120→56). Aprovada; o ferro foi refeito como máquina a vapor.
- **Leva 3** 🔨 (aguardando avaliação no jogo): as 44 peças restantes usam uma **biblioteca de ~28 materiais próprios** (metal, latão, cobre, madeiras, couro, tecidos, vidro, redstone, pedras preciosas, fogo, gelo) com UV 1:1, mantendo as formas de antes. As **ferramentas de mão** (etiqueta `held_in_hand`) agora ficam na mão do golem; antes flutuavam na frente dele.
- **Telas e JEI** (decidido em 26/12/2026):
  - **Estilo A, ferro escuro e latão**, em todas as telas: chapa de ferro escovado, moldura de latão com rebites, plaqueta de título com selo de status, espaços e seta de latão. São sprites de pixel art (`art/ui/sprites.py` → `textures/gui/sprites/`), esticados em nine-slice. 🔨 Aplicado em todas as telas: as dicas longas viraram um botão (i) que mostra o texto ao passar o mouse; textos que não cabem mostram a frase inteira ao passar o mouse; barras de progresso das máquinas viraram a seta de latão; cores escuras do tema antigo foram trocadas.
  - **JEI:** cada receita mostra só entradas → máquina → saídas, com tempo e selo de bônus; o texto explicativo vai para um botão (i). As categorias que eram só texto (combate, trabalho no mundo, rancho, energia, logística, cérebros) saem e viram a **informação do item** no JEI. As estruturas ganham **prévia 3D** girando e a lista de blocos. 🔨 Feito: as máquinas, a Montadora, a Mesa Avançada, as Mineradoras e o Despertar seguem esse padrão; os textos de combate, trabalho no mundo, rancho, energia, logística e pesquisa estão na página de informação de cada item; a aba de estruturas mostra a estrutura em 3D (gira sozinha, arrasta para girar, ▲▼ por camada), a lista de blocos e a peça do operador.
- Nada de imagens de IA reduzidas: pixel art desenhado pixel a pixel.

### 9.2 Como está hoje (provisório)

- Estética **simples, mas bem cuidada**, com proporções bem diferentes entre os materiais. A palha é um espantalho pequeno, a madeira é alta e fina como um tronco com broto no topo, a lã é um balão com cesto trançado e aro dourado, o cobre tem antena e o ferro tem crista metálica.
- **Golems e peças:** no padrão novo (seção 9.1). Faltam as estruturas montadas.
- **Ícones:** 🔨 os 70 redesenhados à mão em pixel art 16×16 (scripts em `art/textures/icon*.py`): contorno na cor do material, luz de cima à esquerda, poucas cores. Os golems montados ficaram mais estilizados (cantos arredondados, brilho), só com olhos.
- **Blocos:** 🔨 46 blocos com pixel art próprio (scripts em `art/blocks/`), no estilo misto decidido em 31/12: os **controladores** usam o material da própria estrutura (tijolo no Fornão, cobre no Espremedor, tábuas na Mesa Avançada...) com cantoneiras de latão e um **símbolo na frente** que diz o que a máquina faz; **portos, upgrades e peças de rede** usam a caixa comum de ferro escuro e latão. Faltam os modelos montados das estruturas.
- **Blob:** texturas do Minecraft (uma delas faltando, `crimson_hyphae`).
- **Estruturas:** 11 de 31 têm modelo montado (`formed_model`); 12 têm 1 peça animada com GeckoLib 4.9.3, com frustum culling e occlusion culling. A **Golem Mãe** é animada com GeckoLib (`idle`, `walk`, `attack`, `slam`, `summon`). Detalhes em [`ANIMACOES.md`](ANIMACOES.md) e [`GUIA-BLOCKBENCH.md`](GUIA-BLOCKBENCH.md).
- **Telas:** tema steampunk desenhado por código (o Fornão ainda usa o fundo da fornalha do Minecraft).

- **Modelos montados (31/12/2026, aprovado):** cada estrutura vira uma máquina simples, sem engrenagens, com friso de latão e **uma parte animada** que mostra o trabalho. Gerados por `art/structures/structures.py` (ladrilhos em `textures/block/structure/`). Sem sombra suave no modelo montado (evita manchas). Estruturas maiores que 3×3×3 vêm em pedaços (`formed/<nome>/<dx>_<dy>_<dz>.json`). Os portos saem da forma da estrutura (o gerador desenha a placa na célula certa); ao montar, o bloco do porto fica invisível, mas continua clicável. `art/tools/check_overlap.py` confere que nenhum modelo tem faces sobrepostas (as que piscam).

## 10. Requisitos de desempenho

**Meta:** centenas de golems num mundo sem pesar o servidor. Referência: o servidor tem **50 ms por tick**; 150 golems trabalhando custam hoje ~1,5 ms.

**Regras que o código segue:**
1. **Golem sem trabalho descansa:** parado no chão, não recalcula física a cada tick (confere uma vez por segundo).
2. **Golem sem ordens fica no posto:** não passeia nem calcula caminhos à toa.
3. **Caminho calculado uma vez por trecho:** só é refeito se acabar ou travar.
4. **Mundo e inventários consultados só quando preciso:** ao chegar, ou de tempos em tempos (~2–4 s), com os golems espalhados no tempo. Uma ordem nova faz o golem reagir na hora.
5. **Replanejar só quando algo muda:** depois de uma leitura da área ou de uma ação. Parado, o golem não refaz a decisão a cada passo.
6. **Golems não empurram ninguém** (os jogadores ainda empurram golems).
7. **Peças só são recalculadas quando mudam;** golem sem cérebro nem roda a IA.
8. **Estruturas e armazenamento parados não custam nada;** as telas só contam itens quando estão abertas.
9. **Na tela:** as partes do golem ficam prontas para desenhar; nada é criado a cada quadro; a carga só é desenhada até 32 blocos.

**Medições** (teste de carga, 150 golems, µs por golem por tick; o computador varia ~±30% entre rodadas):

| Situação | Hoje |
|---|---|
| Golem sem corda (desligado) | ~1,2–1,6 |
| Golem de palha parado | ~1,5–2 |
| Carregador de campo vigiando | ~2,7–3,5 |
| Golem de palha trabalhando (transporte) | ~10–12 |
| Plantador esperando a plantação | ~3,5–4,5 |
| Lenhador sem árvores | ~3–4,5 |
| Golem de lã parado no ar | ~4–5 |
| Golem de lã trabalhando (60 golems) | ~6,5–12 |
| Golem de cobre (tanque) ocioso | ~2,5–5 |
| Golem de lã (RF) ocioso | ~1,2–1,6 |
| Coletor de chão (com Aspirador) ocioso | ~1,7–2,5 |
| Lutador (com Espada) patrulhando área vazia | ~3,5–3,6 |
| Trabalhador de blocos (Colocador/Quebrador/Regador/Martelo/Peneira) ocioso | ~2,16–2,85 |
| Pecuarista (Tesoura/Balde/Cesto de Ração/Cutelo) ocioso | ~2,88–3,68 |
| Caçador de borboletas (Cata-Insetos) ocioso | ~1,83 (era ~2,16–2,26 antes de escolher a borboleta a cada 2 s) |
| Golem programado (Cérebro Avançado, Modo Runas) ocioso | ~2,15 |

Revisão de mecânicas (27/12): medida intercalada com a versão anterior, sem piora fora do ruído.

O que sobra no golem trabalhando é a física de andar do próprio Minecraft, igual para qualquer mob. **Toda mudança em código de golem é medida antes e depois** (ver `AGENTS.md`).

## 11. Extensibilidade e compatibilidade

- **Por dados, já hoje:**
  - formas das estruturas: `data/<mod>/golemmancy_multiblock/<nome>.json`, como desenho em texto ou esquemática do Create (lidas dinamicamente também no JEI);
  - receitas da Montadora de Golems: `data/<mod>/recipe/...json` com `"type": "golemmancy:golem_assembly"` (aceita receitas customizadas de datapacks e KubeJS, refletidas na tela e no JEI);
  - modelos de peças pela regra de nome `models/entity/parts/<item>.json`;
  - sementes extras pela etiqueta `golemmancy:plantable`;
  - receitas comuns de bancada e fornalha (usadas pela Mesa Avançada e Fornão).
- **KubeJS (futuro, não prioritário):** golems, peças, upgrades e estações criados e ajustados por modpacks. Cada sistema novo nasce com dados simples para facilitar isso.
- **Outros mods:** os golems mexem em qualquer inventário (baús, barris, máquinas de outros mods). As integrações de energia com outros mods (FE, Create, Ars Nouveau) estavam no plano antigo; se continuam, está em aberto (D112).
- **Multijogador:** toda a lógica roda no servidor; o cliente só desenha e mostra telas. A Golem Mãe é única (por mundo ou por jogador: D91).

## 12. Arquitetura do código

Código em `src/main/java/com/golemmancy/`:

| Pacote | O que tem |
|---|---|
| `Golemmancy.java` | Entrada do mod: registros, atributos, eventos |
| `registry/` | Registro de itens, blocos, entidades, telas, abas e componentes de dados |
| `entity/` | `BaseGolem` (base comum: peças, combate, carga, múltiplos pontos, área, corda, inventário de árvores, gravar e carregar), 7 golems (`StrawGolem`..`IronGolem`), `FleshBlob` (3 níveis) e `MotherGolem` (chefe final) |
| `entity/ai/` | Os comportamentos: recarga e conserto (`RechargeAndRepairGoal`), combate (`GolemCombatGoal`), carregador de campo (`FieldChargeGoal`), transporte multi-ponto (`TransportItemsGoal`), coleta do chão (`CollectGroundItemsGoal`), operar estação, plantação (`FarmGoal`), lenhador (`LumberGoal`), golem de lã (rede e RF), navegação, lugar para ficar de pé (`WorkSpots`) |
| `entity/part/` | Encaixes de peças |
| `item/` | Chapéu de palha, peças, Batuta e modos, Varinha de Recolher, Golem Recolhido, Cartão de Configuração, Detector 3×3, Livro de Pesquisa, item do controlador |
| `logistics/` | Filtros dos pontos (`PointFilter`), modos de distribuição (`DistributionMode`) e cópia/cola de ordens (`GolemConfig`) |
| `storage/` | Prateleiras, Interface, Conector, redes, chaves de item |
| `structure/` | Multiblocos: definições por dados, controlador, portos, peças da casca, Fornão, Mesa Avançada, Montadora de Golems, Gerador de Energia, Estação de Carregamento, Caixa de Engrenagens e rede de rotação |
| `menu/`, `client/screen/` | Telas (servidor e cliente) |
| `network/` | Mensagens entre servidor e cliente |
| `client/render/` | Desenho dos golems (`HumanoidGolemRenderer` genérico), destaques da Batuta, modelos montados e animações GeckoLib (`AnimatedStructureRenderer`, `MotherGolemRenderer`) |
| `compat/jei/` | Integração completa com o JEI em **17 abas separadas por bloco/estação/ferramenta** (Montadora com `+`, Mesa Avançada Líquido/RF com `+`, Mineradoras, Estruturas Multibloco, Despertar, Processador de Madeira, Suqueira, Decantador, Eletrificador, Farm Aquática, Mobtrap, Cérebros & Pesquisa, Portal & Golem Mãe, Blocos & Habitats, Pecuária & Coleta, Energia & Upgrades, Logística & Controle) + abas vanilla |
| `debug/` | Cronômetro do tick dos golems (teste de carga) |
| `gametest/` | Testes automáticos dentro do jogo, incluindo o de desempenho |

Recursos em `src/main/resources/`:
- `assets/golemmancy/`: modelos, texturas, traduções;
- `data/golemmancy/`: receitas, etiquetas, formas das estruturas e moldes dos testes (`structure/`).

## 13. Estado atual (o que já existe no jogo)

**Golems:**

| Golem | Como nasce | Vida | Carga | Encaixes | Cérebro máx. | Faz |
|---|---|---|---|---|---|---|
| Palha | Chapéu sobre 2 fardos de feno (ou Montadora) | 8 | 8 | cabeça, braços, 1 coração | nível 1 | Transporte, plantação, operar estrutura, correr na roda (mais rápido) |
| Madeira | Coração de Despertar sobre 2 troncos (ou Montadora) | 20 | 12 | cabeça, braços, pernas, 2 corações | nível 2 | Plantação, derrubar árvores, transporte |
| Lã | Coração de Despertar sobre 2 lãs (ou Montadora) | 10 | 16 | cabeça, braços, 1 coração | nível 1 | Voa; trabalha na rede de armazenamento ou transporta RF (4.000 RF por viagem; 12.000 com a Bateria de Cobre; 28.000 com a Bateria Avançada) |
| Argila | Coração de Despertar sobre 2 terracotas (ou Montadora) | 16 | 12 | cabeça, braços, pernas, 2 corações | nível 2 | Especialista em produção (+25% mais rápido em estruturas); opera a Montadora |
| Cobre | Coração de Despertar sobre 2 blocos de cobre (ou Montadora) | 18 (+2 arm.) | 12 (8 baldes) | cabeça, braços, pernas, 2 corações | nível 2 | Especialista em energia e líquidos (+25% corda base, 8 baldes de fluido, +25% rápido em bombas) |
| Pedra | Coração de Despertar sobre 2 pedras/pedregulhos (ou Montadora) | 30 (+4 arm.) | 16 | cabeça, braços, pernas, 2 corações | nível 2 | Imune a fogo e lava; especialista em mineração (+30% rápido em Mineradoras) |
| Ferro | Coração de Despertar sobre 2 blocos de ferro (ou Montadora) | 40 (+6 arm.) | 20 | cabeça, braços, pernas, **3 corações** | nível 2 | +50% rápido em estruturas; opera a Montadora de Golems; +25% em Mineradoras |

**Peças:**

| Peça | Encaixe | Efeito | Receita |
|---|---|---|---|
| Chapéu de palha | Cabeça | Cérebro nível 0 | 4 trigos |
| Cérebro simples | Cabeça | Cérebro nível 1 (área 15×15 e filtros completos) | Cultivador de Cérebros (4 papel + 4 redstone + 2 ouro + 500 mB Suco) |
| Cérebro avançado | Cabeça | Cérebro nível 2 (para Madeira, Argila, Cobre, Pedra e Ferro) | Cultivador de Cérebros (1 Cérebro Simples + 2 diamantes + 4 glowstone + 1.000 mB Suco + 2.000 RF) |
| Pena e tinteiro | Braços | Pesquisar automaticamente na Bancada de Pesquisa | 1 pena + 1 bolsa de tinta + 2 papéis |
| Cesto de bambu | Braços | +8 itens por viagem | 5 gravetos |
| Placa de armadura | Coração | +4 de armadura | 5 ferros + 1 couro |
| Bateria de cobre | Coração | +6.000 corda máx. (+8.000 RF no Golem de Lã) | Mesa Avançada (4 cobres + 2 redstones + 500 mB Suco + 2.000 RF) |
| Bateria avançada | Coração | +18.000 corda máx. (+24.000 RF no Golem de Lã: 28.000 RF por viagem) | Mesa Avançada (Bateria de Cobre + 2 Lingotes Eletrif. + 2 Blocos Redstone + 1.000 mB Suco + 8.000 RF) |
| Tanque interno | Coração | +4.000 mB de fluido · Suco 2× mais econômico no Regador (25 mB) | 4 cobres + 4 vidros + 1 balde |
| Núcleo de eficiência | Coração | −40% gasto de corda · +20% velocidade ao operar estruturas | 4 redstones + 2 ouros + 2 cobres + 1 Caixa de Engrenagens |
| Motor a combustão | Coração | +15% velocidade · queima combustível sólido (na carga ou à mão) para dar corda | 4 ferros + 2 cobres + 1 fornalha + 1 pistão + 1 Caixa de Engrenagens |
| Aspirador de pó | Coração | +2 de raio na área e puxa itens do chão a 4,5 blocos | 1 funil + 2 cobres + 3 ferros + 1 redstone |
| Barril de carga | Coração | +32 itens por viagem (transporte pesado) | 1 barril + 3 ferros + 2 couros |
| Escudo de golem | Coração | +6 armadura e −25% dano recebido em combate | 1 escudo + 5 ferros + 1 ouro |
| Explosão de gelo | Coração | Com vida baixa/fogo: apaga chamas, solidifica lava e congela inimigos | 2 Essências de Blob + 4 gelos compactados + 2 diamantes + 1 ferro |
| Espada / Lança / Besta / Lança-chamas | Braços | Armas de combate (corpo-a-corpo, alcance longo, distância e área de fogo; Ferro +25% dano) | Receitas de ferro/diamante/besta/Essência de Blob |
| Rodas / Pistões / Boia | Pernas | +40% vel. no plano / sobe degraus de 2 blocos (+10% vel.) / anda sobre a água | Tábuas+engrenagem+ferro / pistões+ferro+redstone / lã+tábuas+bote |
| Luvas de forno | Braços | Operar o Fornão | 2 couros + 2 lãs brancas |
| Luvas de couro | Braços | Operar a Mesa Avançada | 4 couros + 1 fio |
| Mãos hábeis | Braços | Operar a Montadora de Golems | 2 ferros + 2 couros + 1 redstone |
| Plantador | Braços | Plantação numa área | 2 enxadas + 1 trigo |
| Machado de golem | Braços | Derrubar árvores numa área | 2 machados + 1 tronco |
| Carregador de campo | Braços | Recarregar golems numa área | 2 ferros + 3 redstones + 1 caixa de engrenagens + 1 cobre |
| Chave inglesa | Braços | Operar a Bomba de Suco | 2 ferros + 2 cobres |
| Tanque de líquido | Braços | Transportar líquidos entre Bombas, Estoques e tanques (sem derramar) | 4 cobres + 4 vidros + 1 balde |
| Picareta de pedra / ferro / diamante | Braços | Operar Mineradora Inicial (nível 1), Média (nível 2) e Avançada (nível 3) | 2 picaretas + 1 pedra / ferro / diamante |
| Colocador / Quebrador de blocos | Braços | Colocar blocos do baú na Área / quebrar blocos da Área e entregar no destino | Distribuidor+tábuas+ferro / picareta+pá+pistão+ferro |
| Colocador avançado de blocos | Braços | Coloca blocos específicos em Pontos de Caminho (filtro mapeado por ordem) ou mudas em grade 3×3 espaçada | Colocador+redstone+ouro+observador+ferro |
| Regador / Martelo / Peneira | Braços | Acelerar plantações (Farinha de Osso ou Suco 3×3) / triturar blocos no lugar / peneirar blocos em recursos | Cobre+balde+farinha / pedregulho+ferro+graveto / tábuas+fios+gravetos |
| Tesoura / Balde de Madeira / Cesto de Ração / Cutelo | Braços | Pecuária: tosquiar lã, ordenhar vacas/água, reproduzir com teto e abater excedentes (Cérebro Simples, poupa nomeados/matrizes) | Tesouras+ferro+couro / tábuas+balde / trigos+tábuas / ferro+redstone+graveto |
| Cata-Insetos | Braços | Captura 4 tipos de borboletas (Dourada, Celeste, Rubi, Esmeralda) no Habitat de Bloco de Açúcar + flores (7 receitas no JEI) | 3 fios + 3 gravetos |
| Pá / Balde de Ferro / Vara de Pesca | Braços | Escava terra/areia/cascalho/argila na Área / coleta Lava, Água e Leite / pesca peixes e tesouros na água | 2 pás+ferro / 4 ferros+balde / 2 varas+fios+tábua |

**Blocos e estruturas:**

| Item | Receita | Uso |
|---|---|---|
| Batuta | 2 gravetos + 1 pepita de ouro | Seleciona golems e dá ordens; modos Rota (multi-ponto c/ cérebro + Cadeira de Controle), Filtro (avançado c/ cérebro), Altura, Área, **Copiar**, **Caminho** (waypoints) e **Programa** (Armário de Peças + tela) |
| Cadeira de Controle | 2 redstones + 1 olho de ender + 4 ferros + 1 lã + 1 ouro | Bloco de comando remoto (até 64 blocos): vincula golem pela Batuta para mover (WASD), atacar (Golem Mãe/Blobs), acionar alavancas/botões/portas e ver telemetria |
| Varinha de recolher | 1 pérola de ender + 1 ouro + 1 graveto | Guarda um golem inteiro (peças, carga, buff, corda e ordens) num item `Golem Recolhido` |
| Cartão de configuração | 2 papéis + 1 pepita de ouro + 1 redstone | Salva ordens de um golem (`Shift + clique`) para arquivar em baús e aplicar em outros (`clique`) |
| Detector de chunks | 4 cobres + 1 bússola + 1 redstone + 1 ametista | Escaneia **3×3 chunks** de uma vez (mapa colorido no chat + resumo na barra de ação) |
| Livro de Golemancia | 1 livro + 1 pena + 1 trigo *(também entregue grátis ao entrar no mundo)* | **Guia completo Steampunk em 12 capítulos didáticos** (primeiros passos, Batuta, Cérebros, Programação Avançada, peças, energia, estruturas, upgrades/mundo, rede de lã, líquidos/mineração, pesquisa, combate) + **Árvore de Pesquisa (24 projetos em 6 ramos)** com bônus passivos reais na fábrica |
| Bancada de pesquisa | Tábuas, mesa de trabalho, estante e pena | Pesquisa projetos da árvore (manual ou automático com golem de Pena e Tinteiro); dá **+50% velocidade** ao Cultivador de Cérebros ao lado |
| Balde de Suco | Extraído da Bomba de Suco com balde | Fluido energético usado nas linhas de líquidos e buffs |
| Coração de Despertar | 4 ferros + 4 redstones + 1 ouro | Item caro consumido para despertar Madeira, Lã e Argila à mão no mundo |
| Porto de golem | Barril entre 2 gravetos | Entrada e saída de itens das estruturas |
| Porto de rotação | Tábuas, ferro e Caixa de Engrenagens (faz 2) | Ponto de entrada/saída de rotação em Geradores e Carregadores |
| Porto de upgrade | Graveto, mesa de ferraria, graveto | Ponto de encaixe de upgrades nas estruturas (1 no Fornão/Gerador/Carregador 1 e 2; 2 na Montadora/Carregador 4; 3 na Mesa Avançada) |
| Fornão | Fornalha cercada de tijolos | Estrutura: fornalha 2× mais rápida, com receita designada, crafting livre e 1 Porto de Upgrade |
| Mesa Avançada | Pedra lisa, tábuas e mesa de trabalho | Estrutura: crafting automático 3×3 + receitas especiais de Líquido e Energia (`golemmancy:advanced_crafting`, `< >` e `+` no JEI), crafting livre e 3 Portos de Upgrade |
| Montadora de Golems | Terracota, tijolos de pedra e mesa de ferraria | Estrutura: produz golems prontos (mais baratos), peças, Catalisadores (Redstone = +50% vel.; Glowstone = Vigoroso), **Suco via Upgrade de Líquidos = ★ Supervigoroso (+50% corda, +40% vida, +15% vel.)** e 2 Portos de Upgrade |
| Gerador de Energia | Pedregulho, tábuas e ferro | Estrutura: golem terrestre corre na roda e gera rotação pelo Porto de Rotação (com reserva interna e 1 Porto de Upgrade) |
| Estações de Carregamento (1 / 2 / 4 vagas) | Tijolos/ferro/redstone (1); 2× Carregador + ferro + engrenagem (2); 2× Duplo + ouro + porto de rotação (4) | 3 estruturas distintas (`3×2×3`, `5×2×3` e `5×2×5`) que recebem rotação pelo Porto de Rotação, recarregam 1, 2 ou 4 golems simultaneamente e consertam feridos |
| Caixa de Engrenagens | Tábuas, gravetos e ferro (faz 4) | Transmite rotação entre Portos de Rotação do Gerador e dos Carregadores |
| Prateleiras | Estantes, tábuas e baú | Estrutura: 216 montes com busca |
| Interface | Tábuas, lã, baús e mesa de trabalho | Pedidos, crafting e fila da rede |
| Conector | Lã, graveto e laje de madeira | Liga um inventário à rede |
| Interface de Entrega | Tábuas, lã e 3 Conectores | Ponto remoto ligado à rede (até 32 blocos): Entrada, 6 Pedidos Contínuos (16/32/64) e Saída usados por jogadores e golems comuns |
| Bloco de Açúcar | 9 açúcares (reversível) | Núcleo do Habitat de Borboletas (máx. 1/chunk, 24 capturas por bloco) |
| Bombas (Suco, Água, Lava) 🔨 | Cobre/pedra/obsidiana + balde + engrenagem | 3 estruturas 3×3×3 funcionais (16.000 mB, baldes, limites por chunk, Cobre +25% rápido) |
| Estoques de Itens (Pequeno / Grande) 🔨 | Barris, tábuas e baús | Funcionais: 1 tipo (4.096 itens) ou até 4 tipos (4 × 4.096); só golems inserem/retiram (jogador configura trava fantasma) |
| Estoques de Líquidos (Pequeno / Grande) 🔨 | Pedra lisa/cobre + vidro + balde/caldeirão | Funcionais: 1 tipo (64 baldes) ou até 4 tipos (4 × 64 baldes); só golems inserem/retiram (jogador configura trava fantasma) |
| Estoques de Energia / RF (Pequeno / Grande) 🔨 | Ardósia, cobre e bloco de redstone | Funcionais: 100.000 RF ou 500.000 RF; só golems (Portos) e Gerador (Rotação); jogador configura modo Entrada/Saída |
| Mineradoras (Inicial, Média, Avançada) 🔨 | Pedra/ferro/ardósia + picareta | Funcionais em **Chunk Rica em Minérios** (máx. 4/nível); exigem Picareta de Pedra/Ferro/Diamante; tabela por dados (`golemmancy:mining`) + JEI; aceitam Manivela (+50%), RF (+50%), Água (+25%), Suco (2× drops) e **Upgrade do Nether** na Avançada |
| Cultivador de Cérebros 🔨 | Materiais + Suco (+ RF) | Produz **Cérebro Simples** e **Cérebro Avançado** (`3×3×3`, 2 Portos + 2 Upgrades); **+50% mais rápido** ao lado de uma Bancada de Pesquisa |
| Portal Dimensional 🔨 | Catalisador (+ Suco / RF) | Invoca **Blobs de Carne** (níveis 1/2/3, máx. 4 ativos) na arena limpa à frente; exige golem lutador; só golems matam Blobs (dropam **Essência** e **Núcleo de Blob**) |
| Montador da Golem Mãe 🔨 | 4 estágios contínuos (itens + Suco/RF) | Monta a **Golem Mãe** (0–100%), desperta a luta final (1–8 golems lutadores; perder recua −25%); vitória dropa o troféu **Amor pelos Filhos** |
| Processador de Madeira 🔨 | Troncos | 1 Tronco → 6 Tábuas (+25% Papel), 12 Gravetos, Descascado (+1 Graveto) ou 12 Lajes; Madeira +30%, RF +50%, Manivela +50% |
| Farm Aquática 🔨 | Água / Suco (opcionais) | Recursos marinhos (Alga, Peixes, Tinta, Prismarinho, Náutilo, Coração do Mar); Água +50% vel., Suco 2× drops, Cobre +25% |
| Mobtrap 🔨 | Operador lutador (+ RF/Suco) | Sorteia drops de Overworld, Nether (Blaze/Magma/Ghast) e End/Raro (Ender/Shulker/Slime) sem gerar mobs; Ferro +25% |
| Eletrificador 🔨 | Itens + RF / Chuva / Raios | Acumula até 100.000 RF (Upgrade, chuva +25/t, tempestade +120/t, raios +15.000 RF); gera **Lingote Eletrificado**, Diamante, Redstone e Núcleo de Blob |
| Suqueira 🔨 | 1–2 itens (+ Água opcional) | 9 receitas de Água e Lava (o Suco só sai da Bomba de Suco) em tanque 16.000 mB drenável por balde ou Golem com Tanque; Cobre +25%, RF +50%, Manivela +50% |
| Decantador 🔨 | Líquido (Upgrade) + 1–2 itens | 4 receitas (Argila, Pedra Luminosa, Obsidiana, Núcleo de Blob); Cobre/Argila +25%, RF +50%, Manivela +50% |
| Transporte Distante 🔨 | Itens + 1–4 Golems de Lã (balões) | Envia 16–64 itens/viagem por endereço via correio global persistido (funciona em chunks descarregados e entre dimensões com 500 RF); modo Recebimento puxa para golems retirarem |
| Upgrades de estrutura (5) 🔨 | Materiais temáticos | **Manivela** (`2×2×2`, +50% vel., só 1 estrutura), **Combustão**, **Líquidos** (8.000 mB), **Energia** (32.000 RF) (100% em 1 estrutura · 50% divididos) e **Upgrade do Nether** (`2×2×2`, converte Mineradora Avançada para recursos do Nether) — todos funcionais |

**Etapas concluídas:** projeto base → primeiro golem → peças → armazenamento → base das estruturas + Fornão → plantação → golem de madeira + machado → energia (corda), gerador, engrenagens, Porto de Rotação e Carregadores (1, 2 e 4 vagas) → argila + Mesa Avançada + Montadora + Carregador de campo + Portos de Upgrade + todas as 27 estruturas/upgrades restantes → Etapa 9 (Cobre, Suco, Chunks Especiais, Bombas, 6 Estoques, Upgrades ativos, Manivela, Supervigoroso, Receitas Líquido/RF, Bateria de Cobre, Lã levando RF) → Etapa 10 (Golems de Pedra e Ferro, 3 Picaretas, Mineradoras Inicial/Média/Avançada + Upgrade do Nether) → Etapa 11 (Cérebros Simples/Avançados, Cultivador de Cérebros, Pena e Tinteiro, Bancada de Pesquisa e Livro da Árvore + UX/UI) → Etapa 12 (Varinha de Recolher, Copiar/Colar, Múltiplos Pontos + 5 Modos de Distribuição, Coleta do Chão, Aspirador, Barril, Bloco de Caminho e renomear na interface) → Etapa 13 (Combate, 6 peças, Blobs de Carne e Portal Dimensional) → Etapa 14 (Golem Mãe, Montador por 4 estágios e troféu Amor pelos Filhos) → Etapa 15 (Peças de Pernas: Rodas, Pistões, Boia; Processador de Madeira, Farm Aquática, Mobtrap, Eletrificador com chuva/raios e Lingote Eletrificado) → Etapa 16 (Suqueira, Decantador e Estação de Transporte Distante com correio global — 100% das estruturas do mod funcionais) → Polimento pós-teste (Livro de Golemancia com Guia em 10 capítulos entregue ao nascer, Pesquisa expandida com 24 projetos em 6 ramos + bônus passivos, e Blobs de tamanhos aleatórios) → Etapa 17 (5 Peças de Interação com Blocos no Mundo) → Etapa 18 (Pecuária Automatizada) → **Etapa 19 (Farm de Borboletas com Bloco de Açúcar, Cata-Insetos e 4 Borboletas com craftings no JEI + Interface de Entrega ligada à rede de lã)** → **Animações GeckoLib (suporte `animated_model` em todas as estruturas + Fornão e Manivela animados)** → **Etapa 21 (7 Peças Modulares Restantes: Pá de Golem, Balde de Ferro, Vara de Pesca, Tanque Interno, Núcleo de Eficiência, Bateria Avançada e Motor a Combustão + JEI)** → **Etapa 22 (Cadeira de Controle remota 64 blocos, Pontos de Caminho na Batuta e Filtros Avançados por Encantamento/Durabilidade/Nome/Tag)** → **Etapa 23 (Programação Avançada com Armário de Peças, Modo Simples, Modo Runas Condicionais e Copiar/Colar)** → **Etapa 24 (Colocador Avançado de Blocos, Divisão por Porcentagem e Golem Mãe Animada com GeckoLib)** → **Etapa 25 (Reforma Visual Leva 1: 70 sprites pixel-art 32×32 para todos os itens, otimização de renderização com Frustum/Occlusion Culling em cache, e modelos + animações GeckoLib para 10 estruturas mecânicas e de fluidos)** → **Etapa 26 (UI Steampunk 100% por código em todas as telas, correção do ofuscamento do Livro + 12 capítulos didáticos, Programação Avançada com 16 ações + 16 condições lógicas + selects com hover, e 17 abas separadas no JEI por bloco/estação)** → **Etapa 27 (Botão `◀ Voltar` e tela maior na Programação, selects/dropdowns em todas as máquinas e filtros + telas mais folgadas, 70 sprites pixel-art 16×16 nítidos, 12 estruturas simplificadas a 1 componente animado cada e novos modelos 3D com texturas próprias 16×16 para os 7 golems)** → **Polimento de 31/12 (modelos montados das 30 estruturas, golems pulam para dentro do Gerador e dos Carregadores, pesquisa trava a era 4+ com aviso na tela do próximo objetivo, e interface secreta de desenvolvedor `/golemmancy dev` com valores ajustáveis e editor de receitas — PLANO §11.1 e §13; pesquisas com suco em mB, 12 projetos que liberam 25 receitas melhores na Mesa Avançada, Caixa de Engrenagens animada e Porto de Rotação ligado ao Create nos dois sentidos; processos das 7 estruturas em receitas de dados, editáveis por datapack e pelo editor; despertar, números das peças, bônus dos golems, pesquisas e objetivos do Livro também em dados — PLANO §13; Bancada de Pesquisa como estrutura 2×1 com livro animado, fila de 5 no grafo, amostras só por golems, custos dobrados e Suco só da Bomba — PLANO §11.1; peça do operador por família, Suqueira com 9 receitas e diamante mais raro; Martelo, Peneira, pesca, borboletas, conserto, Portal, estágios da Mãe, saques dos Blobs, catalisadores da Montadora e custos das estruturas em dados — PLANO §13)**. Há **213 testes automáticos** (mais 2 do lote `create`, com `-Pcreate`), todos passando (a revisão de mecânicas de 27/12 somou 10: carga em pilhas normais, bambu alto, quebrador e baús, colocador e mudas, pesquisa por mundo, peças só em quem sabe usar (D115) e o filtro de entrega na tesoura, peneira, pesca e cutelo (D116)).

## 14. Roteiro

Cada etapa termina com algo **testável no jogo**. A ordem das próximas é uma proposta e pode mudar com o autor.

| # | Etapa | Estado | Resultado no jogo |
|---|---|---|---|
| 0 | Projeto base | ✅ | O mod aparece na lista de mods |
| 1 | Primeiro golem | ✅ | Golem de palha leva itens entre baús, marcados com a Batuta |
| 2 | Sistema modular | ✅ | Tela de peças; cada peça muda o visual e o comportamento |
| 3 | Armazenamento | ✅ | Prateleiras, Interface (pedidos, crafting, fila), Conectores, golems de lã |
| 4 | Base das estruturas | ✅ | Multiblocos por dados, portos, operador pela Batuta, modelo montado, Fornão |
| 5 | Plantação | ✅ | Plantador, modo Área da Batuta (centro + raio) |
| 6 | Golem de madeira + machado | ✅ | Árvores inteiras, inventário de árvores, mudas |
| 7 | Energia (corda) + carregadores | ✅ | Corda dos golems, recarga à mão, Gerador com roda, Engrenagens e Estação de Carregamento com conserto |
| 8 | Argila + estações da Oficina | ✅ | Golem de Argila (+25% em estruturas), Mesa Avançada (+ JEI), Montadora de Golems, Carregador de Campo |
| 9 | Golem de cobre | ✅ | Cobre, Suco, Chunks Especiais + Detector, Bombas, 6 Estoques, Upgrades ativos + Manivela, Supervigoroso, Receitas Líquido/RF, Bateria de Cobre e Lã transportando RF |
| 10 | Pedra, ferro e mineradoras | ✅ | Golems de Pedra (imune a fogo, +30% mineração) e Ferro (3 corações, +50% estruturas, Montadora), 3 Picaretas, Mineradoras (3 níveis + JEI) e Upgrade do Nether |
| 11 | Pesquisa + cérebros | ✅ | Bancada de Pesquisa (manual + golems com Pena e Tinteiro), Livro da Árvore (12 tecnologias / 4 ramos), Cultivador de Cérebros (+50% ao lado da Bancada), Cérebros Simples e Avançados |
| 12 | Ordens avançadas | ✅ | Varinha de Recolher, Copiar/Colar (Batuta + Cartão), vários pontos (4/8) + 5 modos de distribuição, coleta do chão + Aspirador + Barril (+32), Bloco de Caminho (+25% vel.) |
| 13 | Combate + portal dimensional | ✅ | 6 peças de combate (Espada, Lança, Besta, Lança-Chamas, Escudo, Explosão de Gelo), Blobs de Carne (3 níveis), Essência/Núcleo de Blob e Portal Dimensional funcional |
| 14 | Golem Mãe | ✅ | Montador por 4 estágios contínuos (0–100%), chefe Golem Mãe (500 HP, 2 fases, 1–8 lutadores, recuo −25%) e troféu Amor pelos Filhos |
| 15 | Estações especializadas + pernas | ✅ | Peças de Pernas (Rodas, Pistões, Boia), Processador de Madeira, Farm Aquática, Mobtrap, Eletrificador (chuva/raios/RF) e Lingote Eletrificado |
| 16 | Estações finais | ✅ | Suqueira, Decantador e Estação de Transporte Distante (balões + correio global) — **100% das estruturas funcionais** |
| 17 | Interação com blocos no mundo | ✅ | Colocador, Quebrador, Regador (Farinha de Osso / Suco 3×3), Martelo (trituração no mundo) e Peneira (extração de recursos) + JEI |
| 18 | Pecuária automatizada | ✅ | Tesoura, Balde de Madeira (leite/água), Cesto de Ração (reprodução com teto) e Cutelo (Cérebro Simples, poupa nomeados/matrizes) + JEI |
| 19 | Habitats e Interface de Entrega | ✅ | Farm de Borboletas (Bloco de Açúcar, Cata-Insetos, 4 Borboletas com 7 craftings no JEI) e Interface de Entrega ligada à rede de lã |
| 20 | Animações customizadas (GeckoLib) | ✅ | GeckoLib 4.9.3 integrada, campo `animated_model` em todos os multiblocos/upgrades, e modelos animados do Fornão e da Manivela prontos para editar no Blockbench |
| 21 | Peças utilitárias e corações avançados | ✅ | Pá de Golem, Balde de Ferro (Lava), Vara de Pesca, Tanque Interno (+4.000 mB / Regador 2×), Núcleo de Eficiência (−40% corda / +20% vel.), Bateria Avançada (+18k corda / +24k RF) e Motor a Combustão (+15% vel. / recarga própria) + JEI |
| 22 | Cadeira de Controle, Waypoints e Filtros Avançados | ✅ | Cadeira de Controle (comando remoto até 64 blocos: WASD, Atacar, Alavancas/Portas), Batuta modo Caminho (até 8 waypoints cianos) e Filtros Avançados (Encantamento, Durabilidade, Nome e Tag) |
| 23 | Programação Avançada | ✅ | Armário de Peças (Batuta modo Programa, destaque magenta), troca automática de peças, tela com Modo Simples (lista) e Modo Runas (Condição → Ação: Dia/Noite/Baú/Corda) e Copiar/Colar |
| 24 | Colocador Avançado, Divisão % e Golem Mãe Animada | ✅ | Colocador Avançado (blocos designados por Waypoints + filtro ou grade 3×3 de mudas), Divisão por Porcentagem (`50/50`, `70/30`, `80/20`, `60/25/15`, `50/30/20`) e Golem Mãe com animações GeckoLib (`idle`, `walk`, `attack`, `slam`, `summon`) |
| 25 | Reforma Visual — Leva 1 (Sprites + 10 Estruturas Animadas + Oclusão) | ✅ | 70 sprites pixel-art 32×32 próprios para todos os itens do mod, Frustum + Occlusion Culling em cache no renderizador GeckoLib, e modelos montados + animações (rodas, pistões, engrenagens, líquidos subindo/descendo, serra, broca) em 10 estruturas |
| 26 | UI Steampunk por Código, JEI Separado, Livro e Programação Expandida | ✅ | Tema Steampunk 100% por código em todas as 32 telas (botões + selects), bug de ofuscamento do Livro corrigido + 12 tutoriais didáticos, Programação Avançada com 16 ações + 16 condições + seleção de pontos `#1..#8` via dropdown, e 17 abas separadas no JEI |
| 27 | Polimento de UI (Dropdowns + Voltar), Sprites 16×16, 1 Animação/Estrutura e Novos Golems | ✅ | Botão `◀ Voltar` + tela maior na Programação, menus suspensos (select) em todas as máquinas/filtros + telas mais folgadas, 70 sprites pixel-art 16×16 nítidos, 12 estruturas simplificadas a 1 componente animado cada e novos modelos 3D com 24 texturas próprias 16×16 nos 7 golems |

## 15. Mapa dos documentos

| Arquivo | Para quê |
|---|---|
| [`docs/PROJETO.md`](PROJETO.md) | **Este:** definição, estado atual e roteiro |
| [`docs/PLANO.md`](PLANO.md) | Design detalhado de cada sistema: o que existe, o que foi decidido, o que é sugestão |
| [`docs/DUVIDAS.md`](DUVIDAS.md) | Perguntas em aberto (D91, D93...), para o autor responder |
| [`docs/DUVIDAS-respondidas.md`](DUVIDAS-respondidas.md) | Histórico das respostas, já aplicadas no plano |
| [`docs/TESTES-INGAME.md`](TESTES-INGAME.md) | Lista por tópicos do que testar no jogo, com espaço para observações do autor |
| [`docs/ANIMACOES.md`](ANIMACOES.md) | Animações com GeckoLib que existem hoje (provisório: a reforma visual, §9.1, vai substituir) |
| [`docs/GUIA-BLOCKBENCH.md`](GUIA-BLOCKBENCH.md) | Guia prático de modelagem no Blockbench (peças, golems, multiblocos e animações customizadas; provisório, como o anterior) |
| [`docs/arquivo/DESIGN-v1.md`](arquivo/DESIGN-v1.md) | Primeiro rascunho de design (histórico; superado por este e pelo plano) |
| [`AGENTS.md`](../AGENTS.md) | Fluxo de trabalho do agente e boas práticas |
| [`README.md`](../README.md) | Como rodar, testar e gerar o mod |

## 16. Glossário

| Termo | Significado |
|---|---|
| **Batuta** | A ferramenta de comando: seleciona golems e marca as ordens |
| **Ponto de coleta / entrega** | Bloco de onde o golem pega (azul) / onde entrega (laranja) |
| **Área** | Região de trabalho do golem, definida por centro + raio |
| **Peça** | Item equipado num encaixe (cabeça, braços, pernas, coração) |
| **Cérebro** | A peça da cabeça; define o que o golem consegue fazer e o tamanho da área |
| **Estrutura** | Multibloco do mod; precisa de um golem operador |
| **Porto de golem** | Bloco da estrutura por onde os golems põem e tiram itens |
| **Receita designada** | A receita fixa que uma estrutura faz (no estilo Satisfactory) |
| **Rede** | Inventários ligados a uma Interface por conectores |
| **Inventário de árvores** | O espaço extra do lenhador (64 itens) só para o que sai de uma árvore |
| **Corda** | A energia dos golems: gasta ao andar e trabalhar; recarregada à mão ou na Estação de Carregamento |
| **Era** | Fase da progressão, marcada por um material novo de golem |
