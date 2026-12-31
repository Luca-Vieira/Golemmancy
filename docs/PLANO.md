# Golemmancy — Plano detalhado

Design de cada sistema, organizado por tema.
- A **definição do projeto** (visão, pilares, estado atual, roteiro) fica no [`PROJETO.md`](PROJETO.md).
- As **dúvidas em aberto** ficam no [`DUVIDAS.md`](DUVIDAS.md), numeradas. Aqui elas aparecem como **(D12)**.

**Legenda:**
- 🔨 já existe no jogo;
- ✅ decidido, ainda não feito;
- 💡 sugestão do agente, ainda não aprovada.

Em cada tema, o que **já existe** vem primeiro, depois o que está **decidido** e por fim as **sugestões**. Os números das seções não mudam: outros documentos apontam para eles.

---

## 1. Visão

Resumo; a versão completa está no [`PROJETO.md`](PROJETO.md) §3–5.

- ✅ Um mod de **golems modulares** que automatizam a base.
- ✅ **Foco da progressão:**
  - deixar **boa parte dos itens passivos**;
  - **pesquisar novas tecnologias**;
  - construir a **Golem Mãe**, o objetivo final.
- ✅ **Inspiração de fábrica no estilo Satisfactory:** variedade de linhas de produção e de máquinas; cada estrutura de crafting tem uma **receita designada**; upgrades existem, mas não são o centro.
- ✅ **Os golems fazem todo o transporte e a interação.** Sem canos, esteiras nem funis próprios.
- ✅ **O armazenamento precisa ser fácil de acessar:** é o que evita o mod ficar maçante.
- ✅ Texturas do próprio Minecraft sempre que der.
- ✅ **Desempenho é prioridade:** o mundo vai ter muitos golems ao mesmo tempo.
- ✅ Tudo **definido por dados** sempre que possível, para o KubeJS estender no futuro.

---

## 2. Regras gerais

1. ✅ **Cheio = parar e esperar.** Quando o inventário, o tanque, o destino ou a estrutura enche, o golem **para e espera**. 🔨 Já vale para itens: com o destino cheio, o golem nem sai para buscar.
   - **Líquidos nunca são derramados.**
   - Itens nunca são derrubados para o golem continuar trabalhando.
   - 🔨 Antes de quebrar, escavar, peneirar ou tosquiar, o golem confere se o produto cabe na carga. Se não couber, ele entrega primeiro e volta depois. O que já saiu do mundo (uma colheita maior que a carga vazia) fica com ele, nunca no chão.
   - 🔨 A carga guarda pilhas normais, como um baú (64 pedregulhos por pilha, baldes cheios um por um).
2. ✅ **O modo simples está sempre disponível em tudo:** filtros, caminhos, ordens e distribuição. O modo complexo é um extra; o simples nunca some e nunca exige upgrade.
3. ✅ **Comportamento com mais de um passo, ou mais avançado, exige cérebro** (simples ou avançado). Só com o chapéu de palha + peça, o golem faz tarefas de um passo.
4. ✅ **Para onde vai o que o golem produz:**
   - 🔨 as peças de trabalho que colhem, cavam ou pegam itens no mundo têm um **inventário interno de 1 pilha** (+64 de espaço; o Barril de Carga no coração dá mais +32). O valor fica nos dados das peças (`inventory` em `part_stats.json`). (D99)
   - os **golems coletores** continuam existindo para o que cai no chão;
   - líquidos ficam no balde ou tanque; quando enchem, o golem para.
5. ✅ **Golems respeitam a área atribuída, mas não travam** em alvos que estão dentro dela e são inalcançáveis.
   - 🔨 Na plantação e no lenhador, o alvo inalcançável é pulado até a próxima olhada na área.
   - 🔨 Nos demais comportamentos (transporte, coleta do chão, animais, carregador de campo, blocos), o alvo sem caminho fica "inalcançável" por **30 segundos** e o golem passa para o próximo. (D105)
6. ✅ **Toda estrutura depende de um golem atribuído** para funcionar.
7. 🔨 **Golem sem ordens fica no posto** e não passeia.
8. ✅ **Só golems abastecem as estruturas do mod.** Exceções:
   - as **caixas de engrenagens** (e, com o Create instalado, os eixos do Create) levam rotação até as estações de carregamento;
   - 🔨 a **Interface** mexe sozinha nos inventários encostados nela (§8.6).
9. 🔨 **Golems mexem em qualquer inventário:** baús, barris e máquinas de outros mods.

---

## 3. Golems

### 3.1 Materiais

| Material | Especialidade | Corpo | Estado |
|---|---|---|---|
| **Palha** | Começo de jogo: plantar, regar e levar pouco. Poucos upgrades; cérebro até o simples | Pequeno e leve, tipo espantalho | 🔨 |
| **Madeira** | Fazendas e coleta. Também faz **pesquisas de plantação** | Alto e fino, tipo tronco | 🔨 |
| **Lã** | **Só** o sistema de inventários e o transporte de energia | Balão com bracinhos, **voa** | 🔨 |
| **Argila** | Produção e pesquisa. Opera estruturas (+25% mais rápido) e a bancada de pesquisa | Humanoide médio | 🔨 |
| **Cobre** | Energia, manutenção e líquidos. Também faz **pesquisas de líquidos**. Não oxida. +25% corda base (15.000), 8 baldes de líquido e +25% rápido em bombas | Compacto, com bobina nas costas e antena | 🔨 |
| **Pedra** | Mineração e calor: imune a fogo/lava; +30% rápido em Mineradoras; 30 vida, 4 armadura, 16.000 corda, 2 corações | Largo, baixo, pesado | 🔨 |
| **Ferro** | Versão eficiente da argila (+50% em estruturas, opera a Montadora, +25% em Mineradoras); 40 vida, 6 armadura, 18.000 corda, **3 corações** | Robusto | 🔨 |

- ✅ O **golem balão** do transporte distante é parecido com o golem de lã (§8.5).
- 🔨 **Como nasce no mundo (manual):**
  - **Golem de Palha:** **chapéu de palha** sobre **2 fardos de feno** (acessível no começo do jogo).
  - **Demais materiais (Madeira, Lã, Argila e futuros):** exige consumir um **Coração de Despertar** (item caro: 4 ferros + 4 redstones + 1 ouro) sobre **2 blocos empilhados** do material (ou pelo ovo gerador). Usar o Chapéu de Palha nesses materiais avisa o jogador.
  - 🔨 **O corpo copia o bloco de origem** (reforma visual, `PROJETO.md` §9.1): golem de bétula nasce com tronco de bétula, lã vermelha dá balão vermelho, ardósia dá golem de ardósia, terracota de cor dá golem daquela cor. O golem guarda o bloco e o mantém ao ser salvo ou empacotado. Os que saem da Montadora usam o visual padrão do material (carvalho, lã branca, terracota simples, bloco de cobre, pedra). O golem de cobre **não oxida**.
- 🔨 Os golems seguintes de cada material saem **muito mais baratos** pela **Montadora de Golems** (§8.3), sem gastar Coração de Despertar, em formato de item pronto para despertar no chão — e podem sair com **buffs permanentes** usando catalisadores ou **suco** (★ Supervigoroso, §9.1).

**Golems que já existem** 🔨:

| Golem | Vida | Carga | Encaixes | Cérebro máx. | Velocidade |
|---|---|---|---|---|---|
| Palha | 8 | 8 | cabeça, braços, 1 coração | simples | 0,28 |
| Madeira | 20 | 12 | cabeça, braços, pernas, 2 corações | avançado | 0,25 |
| Lã | 10 | 16 | cabeça, braços, 1 coração | simples | voo 0,2 |
| Argila | 16 | 12 | cabeça, braços, pernas, 2 corações | avançado | 0,26 |
| Cobre | 18 (+2 arm.) | 12 (8 baldes) | cabeça, braços, pernas, 2 corações | avançado | 0,26 |
| Pedra | 30 (+4 arm.) | 16 | cabeça, braços, pernas, 2 corações | avançado | 0,21 |
| Ferro | 40 (+6 arm.) | 20 | cabeça, braços, pernas, **3 corações** | avançado | 0,24 |

### 3.2 Encaixes de peças

- 🔨 **Cabeça** (cérebro), **braços** (um par igual: um encaixe só), **pernas** e **coração** (1 a 3, varia por material; o ferro chega a 3).
- 🔨 O material define **quais encaixes** o golem tem, **quais peças** aceita e **quanto rende** com cada uma.
  - 🔨 ✅ **Peça que o golem não sabe usar não encaixa** (D115). A mensagem diz o motivo, e a dica da peça mostra "Só para: ...".
    - Machado: só o golem de **madeira** (só ele corta árvores).
    - Mãos Hábeis: só **argila** e **ferro** (só eles operam a Montadora).
    - Pena e Tinteiro: todos menos o de **palha** (a pesquisa é por ramo de material).
    - Golem de **lã**: nos braços, só o Cesto e a Pena e Tinteiro (ele voa pela rede de armazenamento).
    - A lista de cada golem é a etiqueta `golemmancy:cannot_use/<golem>` (dá para mudar por pacote de dados). Peça nova serve em todos até entrar numa lista.
- 🔨 **Como trocar peças:**
  - **agachar + clique com a mão vazia** no golem abre a **tela de peças**: o golem no meio, só os encaixes que ele tem e um resumo (cérebro, carga, armadura);
  - **clique com uma peça na mão** encaixa direto; a peça antiga volta para o inventário;
  - o encaixe **Carga** (canto superior direito) mostra o que o golem leva; dá para **retirar**, mas não colocar;
  - ao morrer, o golem **solta todas as peças** e a carga;
  - **sem cérebro o golem fica inerte:** não anda, não obedece.
- ✅ **Exceção do combate:** golems com peças de combate têm **dois encaixes de braço**, a **mão principal** e a **mão secundária**.
- 🔨 A tela de peças mostra o **líquido** (e o RF do golem de lã) que o golem carrega.
- 💡 Permitir esvaziar esse líquido num balde ou descartá-lo pela tela.

### 3.3 Cérebros

| Nível | Como obter | O que faz | Estado |
|---|---|---|---|
| **Chapéu de palha** (0) | 4 trigos | Tarefas de **um passo** com a peça certa: transportar, plantar e colher, derrubar árvores, operar estrutura | 🔨 |
| **Cérebro simples** (1) | Cultivador de cérebros | Área 15×15 (raio 7) e filtros completos (aceito por todos os golems) | 🔨 |
| **Cérebro avançado** (2) | Cultivador de cérebros | Tudo do simples; para golems de Madeira, Argila, Cobre, Pedra e Ferro. Até 8 pontos por lado e **programação avançada** (§4.7) | 🔨 |

- 🔨 O cérebro define o **tamanho máximo da área**: chapéu de palha = raio 4 (9 × 9); cérebros melhores = raio 7 (15 × 15).
- ✅ Na pesquisa, os golems precisam de **cérebro** para usar os itens e fazer a pesquisa avançar.
- 🔨 Cada nível gasta **mais corda** ao andar (chapéu = 2/t, simples = 3/t, avançado = 4/t, §9.2); às vezes compensa um cérebro inferior num golem forte.

### 3.4 Peças de braço

| Peça | Função | Estado |
|---|---|---|
| **Cesto de bambu** | +8 itens por viagem | 🔨 |
| **Luvas de forno** | Operar o Fornão | 🔨 |
| **Plantador** (= a antiga enxada) | Ara, planta e colhe plantas, cana, cacto, mudas e outros cultiváveis (§7) | 🔨 |
| **Machado** | Derruba a **árvore inteira** de uma vez. **Não replanta** (D106) | 🔨 |
| **Colocador de blocos** | Coloca blocos do ponto de coleta na área marcada; se ocupado, devolve e espera. Não põe um bloco onde ele não para (muda em cima de pedra) | 🔨 |
| **Colocador avançado** | Coloca blocos em posições escolhidas (Batuta modo **Caminho**, com filtro da coleta mapeado por índice) ou mudas em grade 3×3 espaçada | 🔨 |
| **Quebrador de blocos** | Quebra blocos na área (protege estruturas/chão e não quebra baús, barris nem máquinas com itens; respeita filtro) e leva ao destino | 🔨 |
| **Regador** | Acelera crescimento com Farinha de Osso (1 bloco) ou Suco (50 mB → área 3×3!) | 🔨 |
| **Tesoura** | Tosquia ovelhas na Área marcada e entrega lã no ponto de entrega | 🔨 |
| **Balde de madeira** | Busca baldes vazios, ordenha vacas/coguvacas (ou coleta água) e entrega baldes cheios | 🔨 |
| **Cesto de ração** | Reproduz animais na Área com comida do ponto de coleta, respeitando teto populacional | 🔨 |
| **Cutelo** | Abate excedente de adultos (`golemmancy:farm_animals`); exige Cérebro Simples, poupa filhotes, nomeados e matrizes | 🔨 |
| **Cata-insetos** | Captura borboletas em habitats (Bloco de Açúcar + 4 flores, máx. 1/chunk) | 🔨 |
| **Peneira** | Peneira Cascalho, Areia, Terra, Areia das Almas e Argila em itens sorteados | 🔨 |
| **Martelo** | Tritura blocos no lugar (Pedra → Pedregulho → Cascalho → Areia → Argila...; filtro define parada) | 🔨 |
| **Chave inglesa** | Opera a **bomba de suco** | 🔨 |
| **Picaretas em níveis** | Operam as mineradoras (Pedra = Inicial, Ferro = Média, Diamante = Avançada) | 🔨 |
| **Pá de golem** | Escava terra, areia, cascalho, argila e neve na Área marcada (respeita filtro de entrega) | 🔨 |
| **Balde de ferro** | Coleta **Lava**, Água e ordenha vacas na Área marcada com baldes vazios | 🔨 |
| **Vara de pesca** | Pesca peixes, itens aquáticos e tesouros na beira da água na Área marcada | 🔨 |
| **Luvas de couro** | Operar a Mesa Avançada | 🔨 |
| **Mãos hábeis** | Operar a Montadora de Golems | 🔨 |
| **Carregador de campo** | Recarrega outros golems numa área marcada (religa até desligados) | 🔨 |
| **Pena e tinteiro** | Pesquisar na Bancada de Pesquisa (D38) | 🔨 |
| **Tanque de líquido** | Leva fluidos entre Bombas, Estoques de Líquidos e tanques (4 baldes; Cobre = 8 baldes; nunca derrama) | 🔨 |
| **Combate:** espada, lança, besta, lança-chamas | Armas de combate nos braços (+ Escudo / Explosão de Gelo no coração). Golem de Ferro dá +25% dano | 🔨 |

### 3.5 Peças de coração e pernas

- **Coração:**
  - 🔨 **placa de armadura** (+4), **escudo de golem** (+6 armadura e −25% dano recebido);
  - 🔨 **barril de carga** (+32 itens por viagem), **bateria de cobre** (+6.000 corda / +8.000 RF), **bateria avançada** (+18.000 corda / +24.000 RF no Golem de Lã, que passa a levar 28.000 RF por viagem; Mesa Avançada);
  - 🔨 **tanque interno** (+4.000 mB de fluido; Suco 2× mais eficiente no Regador — 25 mB por área 3×3!);
  - 🔨 **núcleo de eficiência** (−40% gasto de corda e +20% velocidade ao operar estruturas);
  - 🔨 **motor a combustão** (+15% velocidade de movimento e queima combustível sólido na carga ou à mão para recarregar a própria corda; o **Óleo de Semente** queima o dobro do carvão, D93);
  - 🔨 **aspirador de pó:** puxa itens até o golem (4,5 blocos) e **aumenta a área de coleta (+2 raio)**;
  - 🔨 **explosão de gelo:** abaixo de 35% de vida ou sob fogo/lava, apaga chamas, solidifica lava (obsidiana/pedregulho) e congela inimigos próximos (Lentidão III + 4 dano de gelo; recarga 15 s).
- 🔨 **Pernas:**
  - **pés** (padrão);
  - **rodas** (+40% velocidade no plano);
  - **pistões** (sobe degraus de até 2 blocos + 10% velocidade);
  - **boia** (anda sobre a água sem afundar).

### 3.6 Golem de lã

- 🔨 **Já existe:**
  - Entra numa rede com a Batuta (modo Rota, clique na interface); a altura de cruzeiro se marca no modo **Altura**.
  - Carrega 16 itens (o cesto soma mais 8). Só o jogador (e o /kill) consegue feri-lo; não cai.
  - **Voo:**
    - em linha reta: sobe, cruza e desce no conector;
    - se um teto impede a subida, cruza logo abaixo dele; se uma parede bloqueia, sobe mais;
    - preso por muito tempo, desiste e tenta outro lugar.
  - Vários golems de lã na mesma rede dividem o serviço (§8.6).
  - **Leva energia (RF)** entre Upgrades de Energia e Estoques de Energia: 4.000 RF por viagem; 12.000 com a Bateria de Cobre; 28.000 com a Bateria Avançada (§9.2).
  - **Upgrades:** cesto (+8 itens) e baterias maiores.
- ✅ Serve **só** para:
  - alimentar o **sistema de inventários** (§8.6);
  - **levar energia** entre os upgrades de energia, em quantidade considerável por viagem.
- ✅ **Upgrades:** só para **carregar mais itens** e **baterias maiores** (os que existem estão acima).
- 🔨 **Voo em altura de cruzeiro**, marcada para cada rede (modo Altura). Ele só desce para chegar nos conectores.
- ✅ Deve aparecer **o mais cedo possível**, junto com o armazenamento, na **era 2** (logo depois da palha). (D107)
- Ainda falta: desviar de obstáculos complicados (hoje ele só sobe ou passa por baixo).

### 3.7 Golem de madeira

- 🔨 **Já existe:** alto e fino, tipo tronco. Vida 20, carrega 12 itens, tem pernas e 2 corações, aceita todos os cérebros.
- 🔨 Com o **Plantador**, cuida de uma plantação como o golem de palha. Com o **Machado**, derruba árvores (§7). Os braços são um par só, então é um ou outro.
- 🔨 Tem o **inventário de árvores** (64 itens), separado da carga, só para o que sai de uma árvore.
- ✅ Faz as **pesquisas de plantação** (§11).

### 3.8 Ferramentas do jogador

| Ferramenta | Função | Estado |
|---|---|---|
| **Batuta** | Seleciona golems; marca coleta (azul), entrega (laranja), áreas, alturas de cruzeiro, filtros, **pontos de caminho (ciano)**, vincula **Cadeira de Controle** e **copia/cola configurações** (modos em §4.2) | 🔨 |
| **Varinha de recolher** | Transforma o golem num **item que guarda tudo** (`Golem Recolhido`: peças, carga, buff, corda e ordens). Ao ser colocado, ele volta igual | 🔨 |
| **Cartão de configuração** | Salva as ordens de um golem (`Shift + clique`) para arquivar em baús e aplicar em outros (`clique`) | 🔨 |
| **Cadeira de controle** (bloco) | Vincule um golem pela Batuta (modo Rota) e controle-o remotamente em até **64 blocos** (mover com WASD/setas, atacar a Golem Mãe/Blobs, acionar alavancas/botões/portas, chamar até aqui) | 🔨 |
| **Detector de chunks** | Escaneia **3×3 chunks** de uma vez (mapa no chat + resumo) mostrando Suco, Lava e Rica em Minérios | 🔨 |
| **Livro de Golemancia** | Entregue grátis ao entrar no mundo: **Guia em 12 capítulos** + **Árvore de Pesquisa (24 projetos em 6 ramos)** com bônus passivos | 🔨 |

---

## 4. Ordens e logística

### 4.1 Comportamentos básicos

- 🔨 **Transporte:** leva itens do ponto de coleta ao de entrega.
- 🔨 **Colocar e quebrar blocos** já no começo, numa versão simples: peças **Colocador** e **Quebrador** (§3.4).
- 🔨 **Interagir** inclui usar itens em blocos e mexer em alavancas, botões e portas: a ação `Acionar Ponto #` da programação (§4.7) e a **Cadeira de Controle** (§3.8).
- 🔨 Exemplo de comportamento avançado: o **Balde de Madeira** ordenha vacas e enche baldes de água (§6).

### 4.2 Pontos e distribuição

- 🔨 Pontos de **coleta (azul)** e **entrega (laranja)**, marcados com a Batuta. Com o golem selecionado, os blocos ligados a ele aparecem contornados nessas cores.
- 🔨 **A Batuta tem modos**, trocados com **Shift + rodinha do mouse**. O nome do modo aparece no nome do item.

  | Modo | Clique | Shift + clique / agachado |
  |---|---|---|
  | **Rota** | Marca a coleta. Num controlador de estrutura, atribui o operador. Numa Estação de Carregamento, marca onde o golem recarrega. Com golem de lã, liga o golem a uma **interface** (ou carregador) | Marca a entrega. No controlador, remove o operador (ou o carregador) |
  | **Filtro** | Num ponto do golem (coleta ou entrega), abre o filtro daquele ponto | — |
  | **Altura** | Com um golem de lã: a rede dele passa a voar naquela altura | — |
  | **Área** | O bloco vira o **centro** da área, com o maior raio que o cérebro aguenta. Clicar de novo no mesmo centro **diminui o raio** (do 1 volta ao máximo) | Tira a área |
  | **Copiar** | Cola a configuração copiada no golem clicado (respeitando limites do cérebro) | Copia a configuração do golem clicado para a Batuta |
  | **Caminho** | Adiciona ou remove um **ponto de caminho** (até 8, destaque ciano) por onde o golem passa no trajeto | Limpa todos os pontos de caminho do golem |
  | **Programa** | Num baú: marca o **Armário de Peças** (destaque magenta). Num golem com Cérebro Avançado: abre a tela de **Programação Avançada** | Num baú: limpa o Armário de Peças do golem |

  - A área vai de um bloco abaixo a dois acima do centro e aparece contornada em verde.
  - Prateleiras não têm operador: no modo Rota, o controlador delas é um ponto como um baú.
- 🔨 **O mesmo bloco não pode ser coleta e entrega** do mesmo golem (a Batuta recusa e avisa).
- 🔨 **Clique esquerdo com a Batuta limpa a seleção.** A Batuta não quebra blocos nem bate.
- 🔨 **Vários pontos de coleta e entrega**, com cérebro: Chapéu = 1 por lado; Cérebro Simples = até **4**; Cérebro Avançado = até **8**. Clicar num ponto já marcado remove; todos aparecem destacados em azul/laranja.
- 🔨 **Modos de distribuição** (trocados na tela de peças do golem):
  - **rodízio** (padrão), **prioridade** (encher o 1º antes do próximo), **mais próximo**, **mais distante**, **aleatório** e **porcentagem** (`Shift + clique` no botão `Dist:` alterna os perfis `50/50`, `70/30`, `80/20`, `60/25/15` e `50/30/20`, salvo em Copiar/Colar);
  - 🔨 pontos vazios, cheios ou temporariamente inalcançáveis (cooldown de 30 s, D105) são pulados automaticamente.

### 4.3 Filtros

- 🔨 **Já existe (versão simples):** no modo Filtro da Batuta, clique num ponto do golem para abrir o filtro dele.
  - Lista de permitidos ou de bloqueados; lista vazia = tudo passa.
  - Quantidade: livre, por viagem, "deixar X na origem" (na coleta) ou "manter X no destino" (na entrega).
  - No modo simples, compara só o item. Os filtros avançados (abaixo) comparam mais coisas.
- 🔨 **Transporte inteligente:**
  - o golem só pega o que o destino aceita e só quanto cabe lá (ex.: um Fornão fazendo ferro só recebe minério de ferro e combustível);
  - se a ordem mudar e a carga não servir mais ao destino, ele devolve à origem.
- 🔨 **Filtros avançados (Cérebro Simples ou Avançado):** 4 botões adicionais na tela do filtro (**Enc** = encantamentos exatos, **Dur** = durabilidade/dano, **Nome** = nome customizado, **Tag** = qualquer item do mesmo grupo/tag, como tábuas, troncos ou lãs). Com Chapéu de Palha (3 espaços), ficam travados mantendo o modo simples.
- ✅ Filtros valem para itens e líquidos.
- 🔨 ✅ **Filtro de entrega nos trabalhos que produzem** (D116): o golem não faz o trabalho se o filtro recusa tudo o que ele daria.
  - Tesoura: pula a ovelha cuja lã o filtro recusa.
  - Peneira: pula o bloco que nunca dá nada aceito (ex.: só Redstone → peneira Areia, deixa o Cascalho).
  - Vara de Pesca: não pesca se nada da pesca é aceito.
  - Cutelo: não abate o animal que não deixa nada aceito.
  - Quando vem misturado (peneira, pesca, abate), o que o filtro não pediu vai junto para o baú de entrega. Nada some, nada fica no chão.
- 🔨 Os **golems iniciais têm filtros simples**, com poucos itens na lista: com o Chapéu de Palha, 3 espaços; com cérebro, 9.

### 4.4 Caminhos

- 🔨 **Bloco de caminho:** cada golem pode ter o seu, escolhido **na tela de peças do golem** (clique no botão `Caminho` segurando um bloco; clique vazio limpa). Ganha **+25% de velocidade** ao andar sobre esse bloco.
- 🔨 **Pontos de caminho (Waypoints):** marcados com o modo **Caminho** da Batuta (até 8 pontos em sequência, destacados em ciano com trilha ligada; também preservados ao copiar/colar). O golem segue a ordem indo à entrega e a ordem inversa voltando à coleta.
- 🔨 Se o caminho estiver bloqueado/inalcançável, o golem desvia ou marca o alvo em espera por 30 s (D105).

### 4.5 Coleta de itens do chão 🔨

- 🔨 **Todos os golems terrestres** podem coletar itens soltos do chão: basta marcar uma **área** + pelo menos um **ponto de entrega** (sem outra ferramenta de área conflitante).
- 🔨 **Filtro de entrega** vale na coleta do chão (útil quando áreas se cruzam).
- 🔨 **Coleta manual** sem peças (alcance 2 blocos) e **Aspirador de Pó** (coração: soma **+2 ao raio máximo da área** e puxa itens a **4,5 blocos** de distância).
- 🔨 **Barril de Carga** (coração: **+32 de capacidade de carga** para transporte pesado — D111).
- 🔨 **Itens reservados:** cada item no chão fica reservado para o primeiro golem que foi buscá-lo, evitando disputa de caminho.
- 🔨 **Desempenho:** olha a área a cada ~4 s. 150 coletores de chão ociosos custam **~2,4 µs por golem por tick** (~0,37 ms para todos).

### 4.6 Copiar e colar configurações 🔨

- 🔨 **Modo Copiar na Batuta** (`Shift + clique` no golem copia; `clique` cola) e **Cartão de Configuração** (item para guardar em baús; `Shift + clique no ar` limpa).
- 🔨 A configuração inclui: pontos de coleta e entrega, filtros (inclusive avançados), área, carregador, bloco de caminho, pontos de caminho, rede (golem de lã), modo de distribuição e **programa avançado** (copiado quando o destino tem Cérebro Avançado). Ao colar num golem com limite menor (ex.: chapéu de palha), aplica o que cabe e avisa o que foi ajustado. (D94)

### 4.7 Programação avançada 🔨

- 🔨 **Exige Cérebro Avançado (nível 2)** (Madeira, Argila, Cobre, Pedra ou Ferro). Acessada pelo botão **`Prog`** na tela de peças do golem ou clicando no golem com a **Batuta no modo Programa**.
- 🔨 **Armário de Peças:** marque qualquer baú/inventário com a Batuta (modo **Programa**, destaque **magenta**). O golem vai até ele para guardar e trocar suas peças de braço automaticamente (respeitando `cheio = parar e esperar`, nunca derruba peças).
- 🔨 **Sequência de até 12 passos** com **16 ações** (`Equipar Peça`, `Guardar Peça`, `Trabalhar Área`, `Transportar`, `Ir à Coleta #`, `Ir à Entrega #`, `Seguir Caminho`, `Ir ao Ponto #`, `Coletar Chão`, `Ir Recarregar`, `Operar Estrutura`, `Patrulhar/Combate`, `Modo Distribuição`, `Acionar Ponto #` [alavancas/botões/portas/portões], `Esperar`, `Voltar ao 1º`), integrando com todas as peças de braço e pontos marcados pela Batuta.
- 🔨 **Dois modos na mesma tela Steampunk com menus suspensos (select + hover + descrição):**
  - **Modo Simples:** lista ordenada de passos com reordenação (`▲/▼`), selects clicáveis de ação, duração (`5s–60s`), ponto `#1..#8` ou modo de distribuição, e slot dourado de peça;
  - **Modo Runas:** runas conectadas visualmente (`Condição → Ação`) com **16 condições lógicas** (`Sempre`, `Se Dia`, `Se Noite`, `Se Chovendo`, `Corda < 40%`, `Corda ≥ 80%`, `Vida < 50%`, `Com Carga`, `Carga Vazia`, `Coleta c/ Item`, `Coleta Vazia`, `Entrega Cheia`, `Entrega Livre`, `Armário c/ Peça`, `Inimigos Perto`, `Redstone no Ponto #`) — se falsa, pula para a próxima runa.
- 🔨 **Desempenho:** custo zero em golems sem programa ativo; 150 golems programados (Modo Runas) ociosos custam **~1,53–2,15 µs por golem por tick** (~0,23–0,32 ms para todos).

---

## 5. Receitas no mundo

✅ **Dois tipos separados**, os dois definidos por dados. Novos casos podem ser adicionados com facilidade. (D104)

🔨 **Animações genéricas do operador (D104):** cada estrutura escolhe no arquivo da forma (`"operator_animation"`) como o golem operador se mexe enquanto ela trabalha:
- `hammer` (bater: braços sobem e descem um de cada vez) — Suqueira, Montadora, Mineradoras, Armadilha, Montador da Golem Mãe;
- `hands` (mexer as mãos à frente) — Fornão, Decantador, Mesa Avançada, Processador de Madeira, Eletrificador, Cultivador, Transporte a Distância, Upgrade do Nether;
- `spin` (girar no lugar) — Bombas e Portal;
- `hop` (marcha com pulinhos) — Farm Aquática;
- `none` (parado). O Gerador continua com a corrida na roda.

### 5.1 Habitat (estrutura + condições) 🔨

**Farm de borboletas** 🔨:

| Campo | Valor |
|---|---|
| Bloco central | **Bloco de açúcar** (receita: 9 açúcares; reversível) |
| Terreno | Plano |
| Blocos auxiliares | Flores (`minecraft:flowers`), mínimo **4** em raio 3 |
| Limite | **1 por chunk** |
| Área | Golem com **Cata-Insetos** passeia e pula ao redor do bloco |
| Peça exigida | **Cata-insetos** |
| Gasto | 8 cargas × 3 capturas = **24 borboletas** por Bloco de Açúcar, depois some para um Colocador repor |
| Resultado | **4 tipos de borboleta** (Dourada, Celeste, Rubi, Esmeralda) conforme a cor predominante das flores, com **7 receitas de crafting no JEI** (Pedra Luminosa, Lápis-lazúli, Redstone, Pó de Blaze, Farinha de Osso, Esmeralda) (D29) |
| Visual | Apenas partículas coloridas (zero entidades de borboleta) |

- 🔨 Se uma condição deixa de valer (flores quebradas ou mais de 1 Bloco de Açúcar na chunk), o golem **para e espera**.
- 🔨 **Desempenho:** 150 caçadores de borboletas ociosos custam **~1,83 µs por golem por tick** (~0,28 ms para todos; era ~2,26 µs: a borboleta do habitat agora é escolhida a cada 2 s, não a cada passo).
- ✅ **Haverá outros habitats** além das borboletas.

### 5.2 Processamento de bloco (um bloco + peça) 🔨

- 🔨 Um golem com **Martelo** ou **Peneira** nos braços e **Área** marcada trabalha nos blocos elegíveis (com reserva de blocos e cooldown de 30 s para inalcançáveis).
- 🔨 **Dois tipos de resultado:**
  1. **transformar o bloco no lugar** (**Martelo:** Pedra → Pedregulho → Cascalho → Areia → Argila; Ardósia → Cascalho; Netherrack → Areia das Almas; etc.);
  2. **quebrar o bloco em itens** (**Peneira:** Cascalho, Areia, Terra, Areia das Almas e Argila rendem minérios/recursos sorteados levados ao ponto de entrega).
- 🔨 **Transformações em sequência:** o filtro do ponto de entrega no Martelo define o estágio em que ele **para** (ex.: filtro = Areia → tritura Pedregulho → Cascalho → Areia e para!). Sem filtro, tritura até o fim da cadeia.
- 🔨 **Desempenho:** 150 golems trabalhadores de blocos (Colocador, Quebrador, Regador, Martelo, Peneira) vigiando áreas vazias custam **~2,85 µs por golem por tick** (~0,43 ms para todos).
- 🔨 Blocos aceitos e cadeias do Martelo aprovados (D30). Chances e tempos finos ficam para o balanceamento.

---

## 6. Animais 🔨

- 🔨 Peças de braço: **Tesoura de Golem** (lã), **Balde de Madeira** (leite/água com baldes vazios), **Cesto de Ração** (reproduzir) e **Cutelo de Golem** (abate controlado).
- 🔨 Cada tarefa usa uma **área atribuída** + baú de entrada (baldes vazios / comida) e/ou baú de entrega (lã, leite, carne e couro).
- 🔨 **Condições de área:**
  - **Reprodução sempre com teto:** o Cesto de Ração para quando a espécie chega a **12 animais** na área (ou o número `X` configurado em `Manter X` no filtro);
  - **Abate controlado (Cutelo):** só abate **adultos** excedentes acima do mínimo de matrizes (padrão **4 adultos**, ou `Manter X` no filtro de entrega, mínimo 2), **nunca** mata filhotes nem **animais com etiqueta de nome**;
  - **Cérebro:** Tesoura, Balde de Madeira e Cesto de Ração funcionam já com Chapéu de Palha; o **Cutelo exige Cérebro Simples (nível 1+)**;
  - **Lista por dados:** abate apenas entidades na etiqueta `data/golemmancy/tags/entity_type/farm_animals.json` (vaca, coguvaca, ovelha, porco, galinha, coelho, cabra, lhama).
- 🔨 **Desempenho:** 150 golems pecuaristas vigiando currais vazios custam **~3,68 µs por golem por tick** (~0,55 ms para todos).
- ✅ Futuro: despejar leite direto em tanques via upgrade de tanque.

---

## 7. Plantação e árvores

### 7.1 Plantador 🔨

Plantador nos braços (golem de palha ou de madeira) + área marcada no **modo Área** da Batuta.
- O golem **colhe** o que está maduro e **replanta na hora** com a semente da própria colheita.
- **Lugares vazios:** **ara** a terra (terra e grama) e **planta**, lembrando o que havia em cada lugar.
- **Mudas:** planta na terra ou na grama **sem arar**, e nunca na terra arada.
- Sem sementes na carga, busca no ponto de **coleta** (azul). O filtro desse ponto escolhe a semente. Ele confere o baú de longe antes de ir.
- Leva a colheita ao ponto de **entrega** (laranja) quando a carga enche ou o serviço acaba. As sementes que ainda vão ser plantadas ficam com ele.
- Carrega vários tipos de item ao mesmo tempo (trigo + sementes), até a própria capacidade.
- Golems **não pisoteiam** a terra arada.
- Fica ao lado da planta para trabalhar. Lugares que não alcança são pulados até a próxima olhada na área.
- **Sementes aceitas:**
  - as do jogo (trigo, cenoura, batata, beterraba, abóbora, melancia, fungo do Nether...);
  - as mudas;
  - o que estiver na etiqueta `golemmancy:plantable` (para outros mods e o KubeJS).
- **Regras de colheita por tipo:**

| Planta | Colhe | Deixa |
|---|---|---|
| Trigo, cenoura, batata, beterraba | Madura | Replanta |
| Cana, cacto, bambu | Os blocos de cima, de cima para baixo, só o que cabe na carga (o resto fica de pé para a próxima viagem) | A base |
| Melancia, abóbora | O fruto | O caule |
| Arbustos de frutas | As frutas | O arbusto |
| Fungo do Nether, cacau | Maduro | Replanta |

- **Desempenho:** olha a área a cada ~4 s. Parado esperando a plantação crescer, custa ~2,5–4 µs por tick (150 golems: ~0,4–0,6 ms).

### 7.2 Machado (lenhador) 🔨

Golem de madeira com o Machado + área marcada no modo Área + ponto de **entrega** (laranja).
- Derruba a **árvore inteira** de uma vez: troncos e folhas. (D106)
- Tudo o que sai (troncos, mudas, gravetos, maçãs) vai para o **inventário de árvores** (64 itens, separado da carga). Uma árvore comum vai numa viagem só.
- **Árvore grande demais:** o resto fica **guardado no toco**, sem itens no chão, e o golem volta para buscar em mais viagens.
- Só derruba **árvores de verdade:** tronco sobre terra com **folhas naturais** em cima. Pilares e casas de tronco, e folhas colocadas pelo jogador, ficam de pé.
- **Não replanta:** as mudas vão para o baú; um golem com o Plantador as planta.
- **Desempenho:** parado numa área sem árvores, ~3–4 µs por tick, igual ao plantador parado.

### 7.3 Decidido e sugestões

- 🔨 **Árvores, duas formas** que convivem:
  - **modo simples:** plantador, com o jogador deixando livres só os blocos espaçados;
  - **modo complexo:** **Colocador Avançado**, que planta mudas automaticamente em **grade 3×3 espaçada** ou coloca blocos específicos em posições escolhidas com a Batuta (modo **Caminho** + filtro da coleta por índice).
- ✅ **Farinha de osso:** só o **regador** usa. Com o **upgrade de tanque cheio de suco**, acelera mais e de forma mais eficiente.
- 💡 A lista de cultiváveis toda por dados (hoje só as sementes extras têm etiqueta).

---

## 8. Estruturas

- ✅ **Só existe um tipo de cada estrutura**, sempre multibloco. **Não há versões pequenas.** Elas melhoram com upgrades, mas o foco é a variedade de máquinas e de linhas de produção.
- 🔨 O autor desenha as formas com a **esquemática do Create** (`run/schematics/<nome>.nbt`).
- 🔨 Entrada e saída de itens pelos **portos de golem**. A maioria das estruturas também recebe **portos de upgrade** (em quantidades diferentes por estrutura, conforme quantos upgrades ela aceita).
- ✅ **Toda estrutura precisa de um golem atribuído.**
- 🔨 **Peça do operador por família** (✅ D38, 31/12/2026): Mineradoras pedem a Picareta do nível; Bombas, Suqueira, Decantador e Eletrificador pedem **Chave Inglesa**; Processador de Madeira pede **Machado**; Fornão pede **Luvas de Forno**; Cultivador de Cérebros e Montadora pedem **Mãos Hábeis**; Mesa Avançada pede **Luvas de Couro**. Fica no campo `operator_part` da forma (editável por datapack).

### 8.0 Como as estruturas funcionam 🔨

Vale para todas as estruturas do mod (§8.3). Muitas formas ainda são provisórias.

- **A forma vem de um arquivo de dados:** `data/<mod>/golemmancy_multiblock/<nome>.json`. Dá para:
  - escrever um desenho em texto (camadas de baixo para cima);
  - ou apontar para uma **esquemática do Create** (`"schematic": "golemmancy:nome"`, lendo `golemmancy_multiblock/nome.nbt`).
  - Um modpack (ou o KubeJS) pode trocar qualquer forma.
- **Montar:** constrói-se a forma e clica-se no controlador com a mão vazia (ou ele monta sozinho ao ser colocado por último).
  - Se faltar algo, ele avisa qual bloco e onde.
  - Funciona virado para qualquer um dos 4 lados.
- **A base de toda estrutura fica no nível do chão.** Ao colocar o controlador, ele sobe sozinho o necessário (no Fornão, 1 bloco). Exceção: se a estrutura já estiver construída em volta do buraco do controlador, ele fica no buraco.
- **Ajudas para construir:**
  - **Silhueta:** segurando um controlador, aparecem em branco as **arestas** do espaço da estrutura, com a frente virada para você.
    - Azul = onde vão os **Portos de Golem**.
    - Âmbar/laranja = onde vão os **Portos de Rotação**.
    - Roxo = onde vão os **Portos de Upgrade**.
    - Vermelho = bloco no caminho.
    - Verde = bloco que já está certo.
  - **Destaques:** clicar num controlador incompleto destaca por 15 segundos o que falta.
    - Amarelo = bloco faltando.
    - Azul = porto de golem faltando.
    - Âmbar/laranja = porto de rotação faltando.
    - Roxo = porto de upgrade faltando.
    - Vermelho = bloco no caminho.
  - 🔨 **Girar a forma:** clique com a **Batuta** (qualquer modo) no controlador **ainda não montado** gira a forma 90° no sentido horário; o holograma do que falta acompanha na hora e a mensagem diz para onde ficou a frente. Montada, a estrutura não gira (desmonte primeiro). Por isso o operador é atribuído com a Batuta depois de montar.
  - **Construir sozinho:** **Shift + clique** com a mão vazia no controlador preenche os lugares vazios com os blocos do inventário (de graça no criativo) e depois tenta montar. Blocos no caminho não são quebrados; se faltar item, a mensagem diz quais e quantos.
- **Montada:** os blocos da casca viram "peças" com a mesma cara. Quebrar qualquer bloco desmonta tudo, e os outros voltam a ser os blocos originais.
- **Modelo montado (Blockbench):** a estrutura pode ganhar um modelo único que aparece quando ela monta.
  - A casca e o controlador ficam invisíveis; os portos continuam aparecendo. Sem modelo, ela fica com a cara dos blocos originais.
  - **Como fazer:**
    - no Blockbench, faça a máquina **centrada** no bloco do meio e **com a frente para o norte**;
    - salve em `assets/golemmancy/models/block/formed/<nome>.json`;
    - no arquivo da forma, coloque `"formed_model": true`.
  - O Minecraft só aceita modelos de até 3 blocos. Para máquinas maiores, faça em tamanho reduzido e use `"formed_model": {"model": "...", "scale": 2}`.
  - O modelo entra no desenho normal do mundo e não pesa a cada quadro.
  - Hoje 11 das 31 estruturas têm modelo montado, entre elas o Fornão (`block/formed/great_furnace`, ligado com `"formed_model": true`).
- **Portos de golem:** entrada e saída dos itens. Só respondem a golems: funis e canos não põem nem tiram nada.
- **Porto de rotação** 🔨: ponto exato onde a **Caixa de Engrenagens** e os **eixos do Create** entram e saem no **Gerador de Energia** e nas **Estações de Carregamento**. A casca e o controlador não transmitem rotação.
- **Porto de upgrade** 🔨: já faz parte das formas dos multiblocos em quantidades específicas por estrutura (Fornão: 1 · Gerador: 1 · Carregador 1/2/4: 1/1/2 · Montadora: 2 · Mesa Avançada: 3), com posições gravadas no controlador; os upgrades encostados nele já funcionam (§9.1).
- **Operador:** clique no controlador com a Batuta (modo Rota, golem selecionado) para atribuir; com Shift, remove.
  - O operador vai para a frente do controlador e fica ali.
  - A estrutura só trabalha com ele **no posto, com cérebro e com a peça certa** (no Fornão, as **luvas de forno**).
  - A tela mostra o estado: "sem operador", "peça errada", "sem receita", "sem combustível", "saída cheia"...
- **Fornão:**
  - 3 entradas, 1 combustível, 3 saídas;
  - usa as receitas da fornalha comum, com o dobro da velocidade;
  - **receita designada:** clique no espaço dourado com o item;
  - botão de **crafting livre**.
- 🔨 **Animações com a GeckoLib** (campo `animated_model` no arquivo da forma): 12 estruturas têm **1 peça animada** cada, e a Golem Mãe tem animações próprias. A parte parada continua no desenho normal do mundo; só a parte animada é desenhada a cada quadro, só perto do jogador e só quando está à vista. Detalhes em [`ANIMACOES.md`](ANIMACOES.md).
  - A reforma visual decidida no [`PROJETO.md`](PROJETO.md) §9.1 vai refazer esses modelos e animações.

### 8.1 Chunks especiais

| Tipo de chunk | Estruturas | Limite por chunk |
|---|---|---|
| **Com suco** | Bomba de suco | 1 |
| **Com lava** | Bomba de lava | 2 |
| **Rica em minérios** | Mineradoras | **4 de cada nível** |

- ✅ Essas chunks **não podem ser raras** e **duram para sempre**. Uma chunk pode ser de **mais de um tipo**.
- 🔨 O tipo é uma propriedade escondida, sorteada de forma determinística pela semente do mundo (~1 em 4 chunks para cada tipo; uma chunk pode acumular mais de um). As chunks com lava saem na mesma frequência das outras. O **Detector de Chunks** revela na hora o que existe na chunk. (D92)
- 🔨 A **Bomba d'Água** funciona em qualquer lugar sem limite; **Bomba de Suco** exige chunk com suco (máx. 1/chunk) e **Chave Inglesa**; **Bomba de Lava** exige chunk com lava (máx. 2/chunk). Todas funcionam com tela de nível, baldes e golems com Tanque de Líquido (Cobre +25% mais rápido).

### 8.2 Crafting nas estruturas

- 🔨 No Fornão e na Mesa Avançada: **receita designada** + botão **crafting livre**.
- 🔨 **Cada estrutura de crafting tem uma receita designada:** o jogador escolhe o que ela faz, e ela só faz aquilo (com velocidade cheia e transporte inteligente nos portos).
- 🔨 **Crafting livre (D97):** ligado, a estrutura faz a primeira receita completa que os itens recebidos formam, **~25% mais devagar** que a receita designada.

### 8.3 Todas as estruturas

| Estrutura | Entra | Sai | Observações |
|---|---|---|---|
| **Fornão** 🔨 | Combustível + item | Item cozido | Os upgrades de combustão, energia e líquido substituem o combustível |
| **Prateleiras** 🔨 | Itens | Itens | §8.6 |
| **Bomba de suco** 🔨 | — | **Suco**, sem fim | 3×3×3 (1 Porto + 1 Upgrade). Exige chunk com Suco (1/chunk) e operador com **Chave Inglesa** (Cobre +25% vel.). Balde ou golem com Tanque |
| **Bomba d'água** 🔨 | — | **Água**, sem fim | 3×3×3 (1 Porto + 1 Upgrade). Funciona em qualquer chunk sem limite (Cobre +25% vel.) |
| **Bomba de lava** 🔨 | — | **Lava**, sem fim | 3×3×3 (1 Porto + 1 Upgrade). Exige chunk com Lava (máx. 2/chunk; Cobre +25% vel.) |
| **Mineradora inicial** 🔨 | — | Minérios básicos e pedras | 3×3×3 (2 Portos + 1 Upgrade). Exige Chunk Rica em Minérios (máx. 4/nível) e Picareta de Pedra+ (Pedra +30%). Tabela por dados (`golemmancy:mining`) + JEI |
| **Mineradora média** 🔨 | Upgrades opcionais (RF / Água / Suco) | Minérios médios | 3×4×3 (2 Portos + 2 Upgrades). Exige Picareta de Ferro+. RF +50% vel., Água +25% vel., Suco 2× drops |
| **Mineradora avançada** 🔨 | Upgrades opcionais + Upgrade do Nether | Minérios avançados (ou Nether) | 5×4×5 (2 Portos + 3 Upgrades). Exige Picareta de Diamante. **Upgrade do Nether (`2×2×2`)** troca para recursos do Nether (Quartzo, Pedra Luminosa, Ouro, Magma, Detritos Ancestrais). **Sorteio (✅ D40, 31/12/2026):** Avançada: ouro 26%, ferro 26%, redstone 22%, obsidiana 12%, **diamante 8%**, **esmeralda 6%**; Nether: quartzo 32%, pepita 24%, glowstone 19%, magma 12%, netherrack 10%, **detrito antigo 3%** (em `recipe/mining/`) |
| **Farm aquática** 🔨 | Água / Suco (opcionais) | Recursos do mar (Alga, Peixes, Tinta, Prismarinho, Náutilo, Coração do Mar) | 5×3×5 (2 Portos + 2 Upgrades). Água +50% vel., Suco 2× drops, Cobre +25%, Manivela +50% |
| **Suqueira** 🔨 | 1 ou 2 itens (+ Água opcional) | Sempre 1 líquido (tanque 16.000 mB) | 3×3×3 (2 Portos + 2 Upgrades). Receitas: Água de algas, cacto, melancia, neve, gelo e gelo compactado; Lava de magma, blocos de magma e pó de blaze + netherrack (9 receitas, em `recipe/juicing/`). **Não faz Suco** (✅ 31/12/2026: o Suco só sai da Bomba de Suco, num Chunk de Suco). Drenável por balde ou golem com Tanque; Cobre +25%, RF +50%, Manivela +50% |
| **Decantador** 🔨 | **Líquido (Upgrade) + 1 ou 2 itens** | Sempre 1 item | 3×3×3 (2 Portos + 2 Upgrades). 5 receitas (Terra+Água→8 Argila, Areia+Suco→4 Glowstone, Pedregulho+Lava→2 Obsidiana, Essência+Quartzo+Suco→Núcleo Blob, 8 Sementes+250 mB de Suco→Óleo de Semente, D93). Cobre/Argila +25%, RF +50%, Manivela +50% |
| **Eletrificador** 🔨 | Itens + carga (RF, chuva ou raios) | Lingote Eletrificado, Diamante, Redstone, Núcleo de Blob | 3×4×3 com para-raios no topo (2 Portos + 2 Upgrades). Acumula RF do Upgrade, chuva (+25/t), tempestade (+120/t) e raios (+15.000 RF). Cobre +25% |
| **Processador de madeira** 🔨 | Troncos | 6 Tábuas (+Papel), 12 Gravetos, Descascado (+Graveto) ou 12 Lajes | 3×2×3 (2 Portos + 1 Upgrade). 50% mais rendimento que bancada; Madeira +30% vel., RF +50%, Manivela +50% |
| **Mobtrap** 🔨 | Operador lutador (+ RF/Suco nos modos avançados) | Drops de Overworld, Nether e End/Raro | 5×4×5 (2 Portos + 2 Upgrades). Zero entidades reais (sem lag); Ferro +25% vel., Manivela +50% |
| **Cultivador de cérebros** 🔨 | Itens + Suco (+ RF no Avançado) | Cérebro Simples e Avançado | 3×3×3 (2 Portos + 2 Upgrades). **Tanque próprio de suco (8.000 mB)**: golem com Tanque de Líquido despeja pelo porto, Balde de Suco entregue no porto (o balde vazio sai) ou balde na mão do jogador; o Upgrade de Líquidos vira reserva extra opcional. **+50% velocidade** ao lado de uma Bancada de Pesquisa |
| **Mesa avançada** 🔨 | Itens (+ líquidos e energia via upgrades) | Resultado | Forma provisória 3×2×3. Grade 3×3 designada (+ JEI) ou crafting livre; operada com **Luvas de Couro** (Argila +25% rápido). Aceita upgrades de desempenho (ex.: Manivela) e upgrades de líquido e energia que **desbloqueiam novas receitas** consumindo líquidos e energia |
| **Montadora de golems** 🔨 | Itens + catalisador opcional (+ Suco pelo Upgrade de Líquidos) | Golems montados (mais baratos e com buffs), peças e receitas customizadas | Forma provisória 3×3×3. Receitas por dados (`golemmancy:golem_assembly`, aceita datapacks e KubeJS) + aba e botão `+` no JEI. Operada por **Argila ou Ferro com Mãos Hábeis**. Catalisador (também via porto): **Redstone** = +50% velocidade; **Pó de Pedra Luminosa** = golem **Vigoroso** (+25% corda máxima, +20% vida). **Suco** (1.000 mB pelo Upgrade de Líquidos) = golem **★ Supervigoroso** (+50% corda, +40% vida, +15% velocidade) |
| **Estações de carregamento** 🔨 | Rotação (pelo Porto de Rotação) + ingredientes de conserto | Golems recarregados **e consertados** | **3 estruturas diferentes** (para **1, 2 ou 4 golems** ao mesmo tempo, todas no jogo): 1 vaga (`3×2×3`, 2.400 rot, 1R+1U), Dupla (`5×2×3`, 4.800 rot, 1R+1U) e Quádrupla (`5×2×5`, 9.600 rot, 2R+2U). Cada golem ocupa sua própria vaga na frente. Conserta com material do golem (trigo, madeira, lã, argila/terracota) |
| **Gerador de energia** 🔨 | Um golem terrestre **correndo na roda** | Rotação pelo **Porto de Rotação** (com reserva interna) | Forma provisória 3×3×3 (1 Porto de Rotação + 1 Porto de Upgrade). Golems leves/rápidos (palha) rendem mais (§9.2) |
| **Estoques** 🔨 | Itens, líquidos ou energia (RF) | — | **6 multiblocos funcionais** (Pequeno e Grande para Itens, Líquidos e Energia/RF) — §8.7 |
| **Portal dimensional** 🔨 | Catalisador (+ Suco / RF) | Blobs de carne (3 níveis) | 5×4×3 (2 Portos + 2 Upgrades). Exige golem lutador e arena limpa na frente — §8.4 |
| **Transporte distante** 🔨 | Itens + 1–4 balões (Golems de Lã) | Entrega na estação de destino (correio global) | 5×4×5 (2 Portos + 2 Upgrades). Envia lotes (16–64 itens/viagem) até para chunks descarregados ou outras dimensões (500 RF) — §8.5 |
| **Montador da Golem Mãe** 🔨 | 4 estágios contínuos (itens + Suco/RF) | A Golem Mãe (chefe final) | 5×5×5 (4 Portos + 3 Upgrades). Operado por Argila/Ferro com Mãos Hábeis — §10 |

### 8.4 Portal dimensional 🔨

- 🔨 Precisa de uma **arena limpa à frente** (`9×5×9`); se bloqueada, avisa `Arena obstruída`.
- 🔨 Recebe **catalisador** (Carne Podre, Osso, Olho de Aranha, Pedra do Nether ou Creme de Magma) + upgrades opcionais e invoca **Blobs de Carne** de **3 níveis** escolhidos na tela (D47) — além do nível, cada Blob nasce com **tamanho aleatório (`0,72×` a `1,42×`)** que escala visual, sombra, hitbox e atributos (menores são mais ágeis; maiores são mais resistentes, batem mais forte e dropam `+1` Essência extra):
  - **Nível 1 (Menor, 20 HP):** 1 catalisador → dropa 1–2 **Essências de Blob**;
  - **Nível 2 (Voraz, 45 HP):** 1 catalisador + 250 mB Suco ou 1.000 RF → dropa 2–3 Essências + 35% **Núcleo de Blob**;
  - **Nível 3 (Abissal, 90 HP):** 1 catalisador + 500 mB Suco + 2.000 RF → dropa 3–5 Essências + 1–2 **Núcleos de Blob** garantidos.
- 🔨 **Só golems** conseguem ferir e matar os Blobs (ataques de jogadores são bloqueados com aviso), e os Blobs **atacam os golems**.
- 🔨 **Os blobs deixam:**
  - **Essência de Blob** (para peças avançadas de combate como Lança-Chamas e Explosão de Gelo);
  - **Núcleo de Blob** (entrada para o Montador da Golem Mãe).
- 🔨 **Anti-lag:**
  1. limite de **4 blobs vivos** por portal; ao atingir 4, pausa (`Arena cheia (4/4)`);
  2. o blob que não morre em **60 s** derrete automaticamente;
  3. os blobs ficam presos à arena, com IA simples;
  4. o portal só invoca se houver um **golem lutador** atribuído (outros golems lutadores com Área marcada podem lutar juntos na mesma arena).
- 🔨 **Desempenho:** 150 golems lutadores patrulhando áreas vazias custam **~3,5 µs por golem por tick** (~0,54 ms para todos).

### 8.5 Estação de transporte distante 🔨

- 🔨 **Modos Envio e Recebimento:** na tela você dá um **Nome** (endereço, D109) à estação, escolhe o **Destino** (digitando ou ciclando estações registradas com `>`) e alterna entre **Envio** (exige operador) e **Recebimento** (puxa automaticamente para os 6 slots de carga sem exigir operador).
- 🔨 **Balões de Golem de Lã:** coloque de **1 a 4 Golems de Lã montados** no slot dourado; cada balão leva **16 itens por viagem** (até 64 itens) e acelera o despacho. O voo é leve por partículas de nuvem (zero entidades voando).
- 🔨 **Correio global persistido (`DistantTransportSavedData`):** entregas chegam mesmo em **chunks descarregados** (limite de 27 pilhas pendentes por endereço — cheio = parar e esperar).
- 🔨 **Entre dimensões:** ao enviar para uma estação em outra dimensão, exige **Upgrade de Energia** e consome **500 RF** por viagem.
- ✅ Futuro: suporte extra para envio de líquidos e energia, e ligação pela Batuta (D52).
- 🔨 **Não é fim de jogo (era 5).** ~5 s por viagem (mais rápido com mais balões e upgrades), sem distância máxima e sem custo na mesma dimensão. O balanceamento fino fica para depois. (D56)

### 8.6 Armazenamento 🔨

- ✅ **Fluxo:** você pede um item, o golem de lã busca no conector e traz. Nada se teletransporta.
- **Prateleiras** 🔨 (estrutura; forma provisória: parede 3×3 de estantes, controlador no meio, porto de golem embaixo):
  - guardam **216 montes**;
  - a tela tem barra de busca (`@nome` busca pelo mod) e rolagem;
  - clique pega um monte; botão direito pega um; Shift manda para o inventário; com item no cursor, guarda;
  - desmontar não perde nada: os itens ficam no controlador;
  - para guardar mais, colocam-se várias ligadas ao sistema.
- **Conector** 🔨:
  - ao ser colocado, entra na rede da interface mais perto (até **32 blocos** em cada direção); o topo fica azul quando ligado;
  - **direcional** (como o para-raios): gruda no bloco em que foi colocado e **só liga aquele bloco**; os golems chegam pela frente dele;
  - conta como inventário da rede: baús, barris, prateleiras (**por qualquer bloco delas**) e o que mais tiver inventário. Portos de outras estruturas (ex.: Fornão) ficam de fora;
  - um baú com dois conectores, ou as duas metades de um baú grande, contam uma vez só;
  - **tela do conector:** mostra a rede, um **filtro de 27 itens** (permitir/bloquear; lista vazia = tudo; compara só o item) e a **prioridade** (−99 a 99; Shift muda de 10 em 10);
  - **guardar:** a maior prioridade ganha; entre iguais, o inventário que já tem o item; senão, o primeiro com espaço. O filtro só vale para guardar: pedidos tiram de qualquer inventário.
- **Inventários encostados na interface** 🔨 (baú, prateleiras por qualquer bloco...) entram na rede sem conector, e a **interface mesma** tira e guarda neles, sem golem (a cada meio segundo). É a única exceção ao "tudo passa pelas mãos dos golems". Se o inventário também tiver um conector, vale o filtro dele. A interface não avisa "o golem vai buscar" quando tudo vem desses inventários.
- **Interface** 🔨: três abas no topo da tela. Os avisos aparecem dentro da tela. Os atalhos do JEI funcionam na lista.
  - **Rede:** a lista mostra a rede inteira. Clicar num item **faz um pedido**; os golems de lã buscam e deixam na **saída**. Itens colocados na **entrada** são guardados pelos golems. O botão × cancela todos os pedidos.
  - **Crafting** (D61): a grade 3×3 recebe **só o desenho** da receita.
    - Desenhar a receita:
      - clicar num item da lista pega um **fantasma** no cursor; clicar (ou arrastar) na grade desenha ele ali; botão direito ou ESC solta;
      - Shift + clique na lista põe no primeiro espaço livre;
      - com um item de verdade no cursor, clicar na grade também desenha; sem nada, apaga;
      - o botão **"+" do JEI** desenha a receita (com Shift, já pede um monte); quando um espaço aceita vários itens, escolhe o que a rede tem mais.
    - Pedir: clicar no resultado pede 1 crafting; Shift pede um monte.
    - Os golems buscam os ingredientes, e a interface crafta e põe na saída. Pede só o que os ingredientes da rede permitem. Um crafting por vez (pedir de novo a mesma receita soma).
    - 🔨 **Ingredientes por etiqueta** (✅ 31/12/2026): cada espaço aceita qualquer item que a receita aceita ali, não só o desenhado. Ex.: o baú desenhado com carvalho usa qualquer tábua da rede, até misturadas (3 de carvalho + 5 de bétula). Pede primeiro o tipo que a rede tem mais.
  - **Fila:** cada pedido, ingrediente, crafting e item sendo guardado, com quanto espera, quanto está a caminho e quantos golems estão nele. O × de uma linha cancela aquele pedido (o que já está com um golem chega mesmo assim).
- **Vários golems na mesma rede dividem o serviço** 🔨: quem pega um serviço fica com uma **reserva** (a parte do pedido, os itens do baú de origem, os itens da entrada). Outro golem só pega o que sobrou; um pedido grande é dividido entre vários. Entre os baús que têm o item, o golem vai no mais perto.
- 🔨 **Interface de entrega (D96):** ponto remoto ligado automaticamente à Interface principal até 32 blocos (`LINKED` azul no topo). Possui **9 slots de Entrada** (golems de lã levam para o sistema), **6 slots fantasma de Pedidos Contínuos** (meta de 16 / 32 / 64) e **9 slots de Saída** (abastecidos pelos golems de lã). Tanto jogadores quanto golems terrestres comuns podem depositar na Entrada e retirar da Saída!
- 💡 **Ideia a elaborar — crafting automático por demanda:** com um golem delegado à interface, ela crafta sozinha o que for pedido e faltar. As receitas "ensinadas" ficam num bloco novo, encostado na interface. Detalhes (o que o golem faz, como ensinar, limites) ainda serão combinados; não implementar sem conversar.

### 8.7 Estoques 🔨

🔨 **6 estruturas multibloco funcionais** (dois tamanhos cada, para **itens**, **líquidos** e **energia / RF**), sem precisar de operador:

| Tipo | Pequeno (`3×2×3`) | Grande (`3×3×3`) |
|---|---|---|
| **Itens** | **1 tipo** (até 4.096 itens / 64 pilhas) | **Até 4 tipos** (4 × 4.096 itens, sem duplicar) |
| **Líquidos** | **1 tipo** (64.000 mB / 64 baldes) | **Até 4 tipos** (4 × 64.000 mB, sem misturar) |
| **Energia (RF)** | **100.000 RF** (2.000 RF/t · 1 Porto de Rotação) | **500.000 RF** (8.000 RF/t · 2 Portos de Rotação) |

- 🔨 **Estoques são exclusivos de golems:** o jogador **não** insere nem retira itens, líquidos ou RF manualmente (apenas **configura** na tela: trava de item fantasma nos Estoques de Itens, trava de fluido fantasma nos Estoques de Líquidos e modo de fluxo Entrada/Saída nos Estoques de Energia). Toda entrada e saída passa pelos **golems nos Portos de Golem** (e o Gerador carrega RF via Porto de Rotação).
- 🔨 **Prateleiras são para o jogador:** tela grande, com busca e acesso direto (§8.6).

---

## 9. Upgrades de estrutura e energia

### 9.1 Upgrades de estrutura

- 🔨 **Formas, telas e funcionamento (D103):** **Combustão** (1 slot de combustível), **Energia** (`32.000 RF`) e **Líquidos** (`8.000 mB`) são blocos únicos com tela própria encostados num **Porto de Upgrade**; **Manivela** (`2×2×2`, +50% velocidade com golem terrestre) e **Nether** (`2×2×2`) são pequenos multiblocos.
- 🔨 **Limite por estrutura:** definido pelo número de **Portos de Upgrade** dela (Fornão/Gerador/Bombas: 1 · Montadora: 2 · Mesa Avançada: 3).
- 🔨 **Eficiência compartilhada:** encostado em 1 estrutura trabalha a **100%**; encostado em 2 ou mais estruturas trabalha a **50% de eficiência** (rende metade ou consome o dobro). A **Manivela** recusa 2+ estruturas (`Manivela não divide`).
- 🔨 **Abastecimento por golems:** golems abastecem diretamente Combustão (itens), Líquidos (Tanque de Líquido) e Energia (Golem de Lã voando RF); funis e cabos laterais não burlam os golems.
- 🔨 **Efeitos já ativos:**
  - **Manivela (`2×2×2`):** acelera em **+50%** Fornão, Mesa Avançada, Montadora (acumula com Redstone), Bombas de Líquidos e Gerador.
  - **Fornão:** puxa combustível automaticamente de **Combustão** (sólido), **Líquidos** (100 mB de Lava = 1.600 ticks ou Suco = 800 ticks) e **Energia** (400 RF = 200 ticks).
  - **Montadora de Golems + Upgrade de Líquidos (Suco):** 1.000 mB de Suco produz golem **★ Supervigoroso** (+50% corda máxima, +40% vida máxima, +15% velocidade).
  - **Mesa Avançada + Upgrades de Líquidos e Energia:** desbloqueia receitas especiais definidas por dados (`golemmancy:advanced_crafting`, selecionáveis com `< >` ou `+` no JEI), incluindo **Bateria de Cobre** (+6.000 corda máx. no coração; +8.000 RF no Golem de Lã), Coração de Despertar energizado, Engrenagens em lote, Terracota hidratada e Pedra Luminosa energizada.
  - **Gerador de Energia + Upgrade de Energia:** o Gerador carrega o Upgrade de Energia acoplado com RF enquanto o corredor gira a roda.

#### Esquema dos upgrades (papéis fixos, decidido em 31/12/2026) 🔨

Cada upgrade tem **o mesmo papel em todo lugar**. A tela de cada estrutura tem uma **aba à esquerda** com os upgrades que ela aceita (passe o mouse para ver o que cada um faz nela), e a página da estrutura no JEI mostra a mesma lista. A tabela fica no código em `UpgradeSchema`.

| Papel | Manivela | Energia | Líquidos | Combustão |
|---|---|---|---|---|
| **Regra** | +50% de velocidade (golem girando) | +50% de velocidade gastando RF, **ou** libera receitas com RF | Abastece receitas com líquido e dá bônus de produção | Só combustível |

| Estrutura | Manivela | Energia | Líquidos | Combustão / Nether |
|---|---|---|---|---|
| Fornão | velocidade | combustível (RF) | combustível (Lava/Suco) | combustível sólido |
| Gerador | velocidade | o gerador enche de RF | — | — |
| Carregadores (1/2/4) | velocidade da recarga | +50% na recarga (10 RF/tick) | — | — |
| Mesa Avançada | velocidade | receitas com RF | receitas com líquido | — |
| Montadora | velocidade | +50% gastando 400 RF por golem | Suco → ★ Supervigoroso | — |
| Cultivador de Cérebros | velocidade | receitas com RF (Avançado) | reserva extra de suco | — |
| Suqueira / Decantador | velocidade | +50% gastando RF | receitas com líquido | — |
| Processador de Madeira | velocidade | +50% gastando RF | — | — |
| Eletrificador | velocidade | fonte de carga | — | — |
| Farm Aquática | velocidade | — | Água: vel. · Suco: 2× | — |
| Mineradoras | velocidade | +50% gastando RF | Água: vel. · Suco: 2× | Nether (só Avançada) |
| Bombas | velocidade | — | — | — |
| Mobtrap / Portal | velocidade | receitas (modos/níveis) | receitas (modos/níveis) | — |
| Transporte Distante | velocidade | envio entre dimensões | — | — |
| Montador da Golem Mãe | velocidade | estágios com RF | estágios com Suco | — |

| Upgrade | Depende de | Funções |
|---|---|---|
| **Manivela** 🔨 | Um golem terrestre girando | **+50% de velocidade** na estrutura acoplada (máx. 1 estrutura) |
| **Combustão** 🔨 | Itens que queimam | Substitui o combustível do Fornão (100% ou 50% se dividido) |
| **Energia** 🔨 | RF (`32.000 RF`) | Substitui combustível do Fornão; libera receitas com RF na Mesa Avançada; recebe RF do Gerador e de Golems de Lã |
| **Líquidos** 🔨 | Líquidos (`8.000 mB`) | Substitui combustível do Fornão (Lava/Suco); gera **★ Supervigoroso** na Montadora (Suco); libera receitas com líquidos na Mesa Avançada |
| **Nether** 🔨 | Sem operador (multibloco 2×2) | Mineradora Avançada gera recursos do Nether no lugar dos normais |

### 9.2 Energia

- 🔨 **Já existe (corda, recarga, gerador e engrenagens):**
  - **Corda (energia dos golems):** capacidade padrão de 12.000 pontos (~5 min andando sem parar com chapéu). Parado no descanso não gasta nada; andando/voando gasta conforme o cérebro (chapéu = 2/t, simples = 3/t, avançado = 4/t); operando o Fornão gasta 1 a cada 2 ticks.
  - **Dar corda à mão:** clique direito em pé com a mão vazia (ou com a Batuta) dá +25% de corda por clique. Na tela de peças aparece a porcentagem da corda e a vida.
  - **Quando a corda acaba:** o golem **desliga parado onde estiver** (cabeça baixa; golem de lã para inclinado no ar), sem morrer e sem perder a carga, até alguém dar corda.
  - **Retorno automático e conserto:** abaixo de 20% de corda ou 75% de vida, o golem vai até a **Estação de Carregamento** marcada pela Batuta (ou automaticamente a mais próxima em até 32 blocos).
  - **Estações de Carregamento (1, 2 ou 4 vagas)** 🔨: três estruturas distintas — **Simples** (`3×2×3`, 1 vaga, 2.400 rot, 1 Porto de Rotação + 1 de Upgrade), **Dupla** (`5×2×3`, 2 vagas, 4.800 rot, 1 Porto de Rotação + 1 de Upgrade) e **Quádrupla** (`5×2×5`, 4 vagas, 9.600 rot, 2 Portos de Rotação + 2 de Upgrade). Recarregam golems em ~5 s. O golem **pula para dentro** da estação, para a vaga dele (o meio na Simples, os lados do meio na Dupla, os quatro cantos de dentro na Quádrupla), fica parado na pastilha de cobre enquanto recarrega e pula de volta para fora no fim. Golems grandes demais (mais de 1 bloco de largura ou 2 de altura) e golems de lã recarregam de fora, como antes e **consertam golems feridos** consumindo ingredientes do material deles (trigo/feno, tábuas/troncos, lã, argila/tijolo/terracota), abastecíveis pelos Portos de Golem. A tela mostra rotação e `Vagas: X/Y`.
  - **Gerador de Energia** 🔨 (`3×3×3`, 1 Porto de Rotação + 1 de Upgrade): aceita qualquer golem terrestre (golem de lã não pode). O corredor **pula para dentro da roda**, no meio da estrutura (vão de 2 blocos de altura: as camadas 1 e 2 do centro ficam vazias), e corre virado para a frente enquanto o tambor gira; ao largar o posto ele pula de volta para fora. Com um bloco no vão, ele corre do lado de fora, como antes. Geradores montados com a forma antiga (bloco no centro de cima) continuam funcionando, mas o corredor fica de fora até o bloco sair. Golems mais leves/rápidos rendem mais (palha = 16 rot/t, madeira = 12 rot/t, argila = 10 rot/t). O corredor gasta menos corda (1 a cada 2 ticks), e a **reserva interna** (3.200 de rotação) segura os carregadores enquanto ele sai para recarregar e volta.
  - **Porto de Rotação e Caixa de Engrenagens** 🔨: a rotação só sai/entra pelos **Portos de Rotação** (diretamente porto com porto, ou ligada por linhas de Caixas de Engrenagens). A casca não transmite rotação.
  - **Desempenho:** 150 golems sem corda custam ~1,2–1,6 µs/tick (0,18–0,22 ms total); caixas de engrenagens não têm tick e a rede de rotação fica em cache até algum bloco mudar.
  - **Carregador de campo:** peça de braço que faz o golem vigiar uma área marcada e recarregar colegas com corda baixa ou desligados até 90% (pausando o retorno do colega durante a recarga). Desempenho: 150 carregadores vigiando custam ~2,3–3,5 µs/tick.
  - **Logística aérea de RF (Golem de Lã) e Bateria de Cobre** 🔨: o **Gerador de Energia** carrega Upgrades de Energia acoplados e Estoques de Energia (via Porto de Rotação). Com a **Batuta (modo Rota)**, o **Golem de Lã** voa levando **4.000 RF** por viagem (**12.000 RF** com a **Bateria de Cobre** no coração; **28.000 RF** com a **Bateria Avançada**) entre Upgrades de Energia e Portos de Estoques de Energia. Desempenho: 150 golems de lã (RF) ociosos custam ~1,2–1,4 µs/tick.
  - **Eletrificador** (estrutura, §8.3) e **motor a combustão** (peça de coração, §3.5) 🔨.
- 🔨 **Caixa de Engrenagens animada** (✅ decidido em 31/12/2026): caixa de ferro escuro e latão com uma janela redonda em cada face. A engrenagem da janela **gira enquanto passa rotação** e para sozinha uns 2,5 s depois que a rotação para (carregadores cheios ou gerador parado). É uma textura animada trocada pelo estado do bloco: custa o mesmo que um bloco comum.
- 🔨 **Ligação com o Create, nos dois sentidos** (✅ decidido em 31/12/2026). Só vale com o Create instalado; sem ele nada muda.
  - **Create → Carregador:** um eixo do Create encostado no Porto de Rotação de um Carregador (ou Estoque de Energia) vira rotação para ele: **8 RPM = 1 de rotação por tick** (um motor a 64 RPM rende como um golem na roda). Pesa **4 de carga por RPM** na rede do Create.
  - **Gerador → Create:** enquanto um golem corre na roda, o Porto de Rotação do Gerador **gira os eixos encostados a 32 RPM**, com força igual à saída do golem por RPM (palha: 12 × 32 = 384 de capacidade). O Gerador continua mandando rotação pelas Caixas de Engrenagens ao mesmo tempo.
  - O porto aceita eixo em **qualquer face**. Com o Create, as óculos de engenheiro mostram a carga e a força do porto.
- Em aberto:
  - ✅ **RF/FE de outros mods (D112):** o Carregador aceita RF/FE de cabos (Mekanism, Thermal etc.) pelos Portos de Rotação, depois da pesquisa **Automação Industrial**. Cada **20 RF = 1 de rotação** (ajustável: `charger.rf_per_rotation` no `/golemmancy dev`). O recurso fica nos dados do projeto (`"unlocks": {"features": ["charger_rf"]}`). Ars Nouveau e outros ficam de fora.

---

## 10. Objetivo final: a Golem Mãe 🔨

- 🔨 **Montador da Golem Mãe (`5×5×5`, 4 Portos de Golem + 3 Portos de Upgrade, Argila/Ferro com Mãos Hábeis):**
  - recebe itens e líquidos/RF **continuamente** pelos portos e upgrades;
  - tem uma **barra de progresso por 4 estágios (0–100%)** que **nunca cai sozinha**;
  - mostra partículas crescentes no interior oco `3×3×3` conforme os estágios avançam.
- 🔨 **Entradas dos 4 estágios** (conectando as grandes linhas de produção; nos dados, em `recipe/mother_stage/`, e um datapack pode mudar ou somar estágios):
  - **Estágio 1 (0–25%):** 16 Blocos de Ferro + 16 Blocos de Cobre + 2.000 mB de Suco;
  - **Estágio 2 (25–50%):** 8 Diamantes + 8 Detritos Ancestrais + 10.000 RF;
  - **Estágio 3 (50–75%):** 2 Cérebros Avançados + 4 Baterias de Cobre + 4.000 mB de Suco;
  - **Estágio 4 (75–100%):** 8 Núcleos de Blob + 16 Essências de Blob + 20.000 RF.
- 🔨 **Uma Mãe acordada por jogador** (D91): quem já tem uma acordada recebe o aviso "Você já tem uma Golem Mãe acordada". Depois de vencê-la (ou se ela sumir), pode acordar outra.
- 🔨 **A luta final (500 HP, 10 armadura, barra de boss roxa):**
  - **só golems podem matá-la** (ataques de jogadores são bloqueados com aviso);
  - **ataca todas as criaturas por perto** (golpe pesado, onda de choque em área e invoca 2 Blobs Vorazes ao cair abaixo de 50% de vida);
  - se todos os golems lutadores forem derrotados (10 s sem lutadores), ela **recua para o Montador** e **perde 25% do progresso** (volta ao estágio 3/4).
- 🔨 **Lutadores limitados a 1–8 golems** posicionados na arena ao clicar em `Despertar a Golem Mãe`.
- 🔨 **Recompensa:** ela deixa o troféu épico **"Amor pelos Filhos"** (não consumido; clicar direito num golem aplica **★ Supervigoroso** + cura e corda 100%). (D90)
- 🔨 **Cadeira de controle** (§3.8): o jogador pode controlar um golem durante a luta e atacar a Golem Mãe e os Blobs. (D89, D114)
- ✅ **Apoio futuro:** refinar as entradas com as estações extras (Suqueira, Decantador, Eletrificador, Farm Aquática, Borboletas).

---

## 11. Progressão por pesquisa

### 11.1 Como a pesquisa funciona

1. 🔨 **Cada tecnologia é um projeto** que pede até **4 amostras** de itens (inclusive peças, Lingotes Eletrificados, Cérebros e Essências), entregues **só por golems** na **Bancada de Pesquisa** (✅ 31/12/2026: o jogador não põe mais nada; a Bancada guarda quanto já chegou de cada amostra).
   - 🔨 **Custos dobrados** (✅ 31/12/2026): todos os 36 projetos pedem o dobro de amostras (peças únicas, como o Machado, continuam 1), o dobro de suco e o dobro de tempo de trabalho do golem. Tudo nos arquivos de `golemmancy_research/`.
   - 🔨 **Suco em mB** (✅ 31/12/2026): os projetos com suco pedem **2.000 mB** no tanque da Bancada (4.000 mB). Entra só por golem com **Tanque de Líquido** (rota até a Bancada). A tela mostra a barra laranja do suco. Projetos: Agro Indústria, Alquimia Suco, Mestria Fluida, Solo Vivo e Síntese Doce.
   - 🔨 **Bancada é uma estrutura 2×1** (✅ 31/12/2026): a Bancada (controlador) + **1 Estante de livros** ao lado. Gira com a Batuta antes de montar; a forma está em `golemmancy_multiblock/research_bench.json`. Montada, vira uma mesa com estante, tinteiro e um **livro aberto que vira as páginas enquanto um golem pesquisa**. Sem montar, não pesquisa (Bancadas antigas param até ganharem a Estante; as amostras guardadas viram contadores).
   - 🔨 **Fila no grafo** (✅ 31/12/2026): a tela mostra o grafo dos 36 projetos (uma linha por ramo). Clicar num projeto põe na fila (até **5**); clicar de novo tira. Pôr um projeto travado põe antes o que falta para ele. Quando o 1º da fila fica pronto, a Bancada passa sozinha para o próximo e os golems passam a trazer as amostras dele.
   - 🔨 **A barra só anda com um golem pesquisando** (golem do ramo com Pena e Tinteiro ao lado). Não existe mais o "+10% por clique".
2. 🔨 **Pesquisa em árvore:** **24 tecnologias em 6 ramos** com pré-requisitos, exibidas no **Livro de Golemancia** (entregue grátis ao entrar no mundo junto com o **Guia em 12 capítulos**; progresso salvo no mundo).
3. 🔨 **Começo de jogo:** a pesquisa sempre precisa de golems com Pena e Tinteiro; o jogador escolhe a fila e liga os circuitos.
   - 🔨 **Minigame do 1º projeto de cada ramo (D102, virou destrave em 31/12/2026):** quando esse projeto chega ao 1º lugar da fila, o botão **Resolver** abre um painel 4×4 de canos. Cada clique gira uma peça 90°; o caminho ligado à entrada acende em ciano. Ligar a entrada (esquerda) à saída (direita) **destrava** o projeto; daí em diante é o golem quem anda a barra, como nos outros.
   - Qual projeto pede o minigame fica nos dados (`"minigame": true` no arquivo do projeto; também na página Progressão do `/golemmancy dev`).
4. 🔨 **Cada ramo de pesquisa pede um golem específico** (com cérebro e **Pena e Tinteiro**) e concede **bônus passivos reais na fábrica** a cada projeto concluído:

| Ramo | Golem | Bônus passivo por projeto |
|---|---|---|
| Plantações | Madeira | `+5%` velocidade em estações (até `+20%`) |
| Geral / produção | Argila | `+6%` velocidade em estações (até `+24%`) |
| Líquidos | Cobre | `+8%` velocidade em estações de líquidos (até `+32%`) |
| Mineração | Pedra | `+8%` velocidade em Mineradoras (até `+32%`) |
| Logística | Lã | `+2` capacidade de carga em todos os golems (até `+8`) |
| Combate | Ferro | `+8%` dano de combate dos golems (até `+32%`) |

5. ✅ **A Golem Mãe é a última etapa.**
5b. 🔨 **Pesquisa libera receitas** (✅ decidido em 31/12/2026). Cada ramo ganhou **2 projetos de receita** (de 24 para 36). Eles **não dão bônus** (os tetos acima continuam) e liberam **receitas melhores na Mesa Avançada** (mais barato ou mais por vez). Sem a pesquisa, a Mesa mostra "Precisa de pesquisa"; o JEI mostra um cadeado e a pesquisa no (i). No Livro, os projetos de receita têm um cantinho dourado e a dica diz o que liberam.

| Ramo | Projeto (pede) | Libera na Mesa Avançada |
|---|---|---|
| Plantações | **Celeiro** (Silvicultura) | 2 Cestos (8 gravetos + 1 linha) · 6 farinhas de osso (8 sementes + 250 mB suco) · 2 Chapéus de palha (6 trigos + 250 mB água) |
| Plantações | **Solo Vivo** (Celeiro + Botânica) | 2 Cestos de ração · 4 blocos de musgo (pedregulho + farinha de osso + água) |
| Produção | **Série** (Cultivo de Cérebros) | 2 Luvas de couro · 2 Luvas de forno (qualquer lã) · 2 Mãos Hábeis (+1.000 RF) |
| Produção | **Fundição** (Série + Indústria) | 3 Corações de Despertar (+500 mB suco, 4.000 RF) · 2 Placas de armadura (+2.000 RF) |
| Líquidos | **Vasos** (Alquimia Suco) | 2 Tanques de líquido · 2 Tanques internos |
| Líquidos | **Síntese Doce** (Vasos + Profundezas) | Regador barato |
| Mineração | **Têmpera** (Veios Fundos) | Picareta de ferro com 5 ferros (lava) · 2 Picaretas de pedra |
| Mineração | **Malha Diamante** (Têmpera + Perfuração) | Picareta de diamante com 5 diamantes (lava + 4.000 RF) |
| Logística | **Granel** (Redes Inteligentes) | 8 Conectores · 3 Portos de Golem |
| Logística | **Bolsos Fundos** (Granel + Carga Pesada) | Barril de carga e Aspirador mais baratos |
| Combate | **Armas Forjadas** (Comando Neural) | Espada e Escudo de golem sem gastar espada nem escudo |
| Combate | **Blindagem** (Armas Forjadas + Estudos Abissais) | Explosão de gelo barata · 2 Lanças |

   - As receitas ficam em `data/golemmancy/recipe/advanced_crafting/` com o campo `"research"`; dá para criar outras pela interface de desenvolvedor ou à mão.
6. 🔨 **Travas de pesquisa** (✅ decidido em 31/12/2026: "travar o avançado"; a aba Progresso continua como está). As eras 1–3 ficam livres. Da era 4 em diante, a estrutura **não monta** e o golem **não desperta nem sai do item** sem a pesquisa do ramo. A ordem evita becos sem saída: a argila pesquisa o que libera o cobre, o cobre o que libera a pedra, a pedra o que libera o ferro.

| Libera | Pesquisa | Quem pesquisa |
|---|---|---|
| Golem de cobre | Oficina | Argila |
| Espremedor e as 3 Bombas | Hidráulica | Cobre |
| Decantador | Alquimia Suco | Cobre |
| Eletrificador | Indústria | Argila |
| Golem de pedra | Hidráulica | Cobre |
| Mineradora Básica / Média / Avançada | Pedreira / Veios Fundos / Perfuração | Pedra |
| Fazenda Aquática | Botânica | Madeira |
| Transporte Distante | Carga Pesada | Lã |
| Golem de ferro | Veios Fundos | Pedra |
| Armadilha | Forja Ferro | Ferro |
| Portal Dimensional | Comando Neural | Ferro |
| Montador da Golem Mãe | Golem Mãe | Ferro |

   - Estruturas montadas antes da trava continuam funcionando; a trava vale para montar de novo.
   - **Onde aparece:** cadeado no nó da aba Progresso e na estrutura do JEI; a dica da pesquisa no Livro diz "Libera: ..."; clicar no controlador travado diz qual pesquisa falta.
   - A regra de jogo `golemmancyResearchLocks` desliga as travas (para servidores e para os testes automáticos).
   - A lista fica no código em `ResearchLocks`.

### 11.2 💡 Eras (vamos ajustando aos poucos, D87)

| Era | Golem novo | O que libera |
|---|---|---|
| **1. Despertar** | Palha | Sem pesquisa: chapéu, cesto, Batuta, plantador, colocador e quebrador simples, coleta manual, varinha de recolher, **bancada simples de pesquisa** |
| **2. Colheita** | Madeira + **Lã** | Machado, tesoura, balde, animais, processador de madeira, peneira e martelo, habitat de borboletas, **prateleiras, interface, conectores e estoques** |
| **3. Oficina** | Argila | Fornão, mesa avançada, montadora, cultivador de cérebros, suqueira, decantador, carregadores, manivela, gerador |
| **4. Corrente** | Cobre | Engrenagens, upgrades de combustão, energia e líquidos, eletrificador, bombas d'água e de suco, detector de chunks, regador com tanque |
| **5. Profundezas** | Pedra | Mineradoras inicial e média, bomba de lava, farm aquática, aspirador, **transporte distante** |
| **6. Indústria** | Ferro | Mineradora avançada + Nether, portal dimensional, peças de combate, cérebro avançado, programação avançada, cadeira de controle |
| **Fim** | — | Montador da Golem Mãe |

- 💡 Cada era termina num **gargalo** que empurra para a próxima. Exemplos:
  - na Colheita, muita matéria-prima crua parada nos baús;
  - na Oficina, golems demais para dar corda à mão.

### 11.3 Aba Progresso do Livro 🔨

- ✅ Decidido em 31/12/2026: **objetivos que se marcam sozinhos**, sem recompensa, só para guiar.
- O Livro tem 3 abas: **Guia**, **Progresso** e **Pesquisa**.
- A aba Progresso mostra **33 objetivos em 7 linhas (as eras do §11.2)**, ligados por linhas:
  - verde = feito; **dourado piscando = próximo passo** (pré-requisitos feitos); escuro = ainda trancado;
  - passar o mouse mostra o que fazer e o que falta antes;
  - o rodapé diz o próximo passo.
- Os objetivos se marcam quando: um golem daquele tipo entra no mundo, a estrutura monta, a peça é encaixada, a primeira pesquisa termina, a Golem Mãe cai. Vale para o mundo todo (como a pesquisa).
- 🔨 **Aviso na tela** (✅ decidido em 31/12/2026: "Livro + aviso na tela"): ao completar um objetivo aparece um aviso no canto da tela com o objetivo feito e o próximo passo; se o próximo estiver travado, o aviso diz qual pesquisa fazer. Substitui a mensagem no chat.
- Objetivos travados por pesquisa mostram um cadeado, e o rodapé diz "primeiro pesquise ...".
- A lista fica no código em `ProgressMilestones`.

---

## 12. 💡 Linhas de produção (exemplos)

Cada linha mostra **quem faz o quê**. As setas (→) são transporte feito por golems.

- **Madeira (era 2):** golem de madeira + machado derruba as árvores → toras no baú → golem de palha + plantador replanta as mudas → *(era 3)* mesa avançada faz tábuas e gravetos.
- **Carvão (era 3):** toras → Fornão (argila + luvas de forno) → carvão vegetal. Parte do carvão **volta como combustível do próprio Fornão**: é uma linha que se sustenta sozinha.
- **Novos golems de argila (era 3):** golem de madeira + pá cava argila no rio → Fornão queima em terracota → montadora monta o corpo.
- **Plantação acelerada (era 1 em diante):** golem de palha + regador acelera a plantação → golem com plantador colhe → golems de lã guardam na rede.
- **Suco (era 3, ✅ D86):** só sai da **Bomba de Suco** num Chunk de Suco, liberada pela pesquisa Dinâmica de Fluidos (golem de cobre).
- **Cérebros (era 3 em diante):** cana (plantador) → papel (mesa avançada) → pesquisa **libera a receita** → cultivador de cérebros produz cérebros simples.
- **Minério (eras 5–6):** mineradora + golem de pedra + picareta → minério → golem com rodas leva ao Fornão → lingotes → golems de ferro, baldes de ferro e peças.

**A ideia que une tudo:** as linhas **fabricam as peças e os corpos dos próximos golems**. A base cresce produzindo a própria força de trabalho.

## 13. Interface secreta de desenvolvedor 🔨

✅ Decidido em 31/12/2026: **tela + arquivos**. Só para operadores (nível 2 ou cheats ligados); não aparece para jogadores comuns.

- **`/golemmancy dev`** abre a tela de valores. As páginas **Valores** e **Receitas** ficam no alto, à direita.
  - Abas à esquerda: cada golem, **Corda**, **Estruturas** e **Pesquisa**.
  - Cada linha tem o nome, o campo e o **padrão do código**, em colunas fixas. Texto que não cabe ganha "…" e aparece inteiro ao passar o mouse, junto com a explicação e os limites.
  - Valor mudado fica dourado; valor fora dos limites ou inválido, vermelho. Lista longa rola com a roda do mouse.
  - **Salvar** vale na hora para o mundo todo (golems já no mundo também). **Padrão da aba** volta a aba ao padrão.
- **Valores que dá para ajustar hoje:**

| Aba | Valores |
|---|---|
| Cada golem | vida, velocidade, carga, corda máxima, rotação na roda do Gerador |
| Corda | corda baixa (%), gasto ao andar (×), rotação por tick do Carregador, corda por rotação |
| Estruturas | velocidade de todas as estruturas (×) |
| Pesquisa | tempo dos projetos (×) |

- **Editor de receitas** (reformado em 31/12/2026), no jeito do JEI:
  - **Abas por tipo:** Bancada (102 receitas do mod), Fornalha, Mesa Avançada (31), Montadora (18) e Mineradoras (22).
  - **À esquerda:** busca e lista das receitas da aba, com o ícone do resultado. Uma bolinha mostra a situação: dourada = alterada, vermelha = desativada, verde = criada por você.
  - **No meio:** a receita aberta, desenhada como no JEI (grade 3×3, as 4 entradas da Mesa e da Montadora, o resultado). Abaixo, os números de cada tipo:
    - Bancada: com desenho ou livre;
    - Fornalha: tempo e experiência;
    - Mesa Avançada: tempo, líquido (clique no balde para trocar entre suco, água e lava) e mB, energia (RF) e pesquisa exigida;
    - Montadora: tempo;
    - Mineradoras: qual mineradora e peso do sorteio;
    - **processos das estruturas** (uma aba cada, só com ícone; o nome aparece ao passar o mouse): Suqueira (entradas, líquido que entra e líquido que sai), Decantador (entradas, líquido e resultado), Eletrificador (entrada, resultado e RF), Cultivador de Cérebros (3 entradas, suco, RF e tempo), Processador de Madeira (tronco, resultado, bônus com chance e modo), Farm Aquática e Armadilha (resultado, peso do sorteio, quantidade mínima e máxima; a Armadilha também tem o modo Overworld, Nether ou End).
  - **À direita:** todos os itens do jogo (os do mod primeiro), com busca.
  - **Como montar:** clique num espaço para marcá-lo e depois num item à direita. **Shift + clique** no item usa a etiqueta dele (ex.: qualquer tábua), marcada com **#**. Botão direito limpa o espaço; a roda do mouse muda a quantidade.
  - **Salvar** confere a receita com o próprio leitor do Minecraft (uma receita estragada é recusada com o motivo), grava e recarrega: vale na hora.
  - **Desativar** desliga uma receita do mod; **Restaurar** volta à original. Numa receita criada por você, o botão vira **Apagar**. **+ Nova receita** começa uma do tipo da aba, com nome.
- **Arquivos (valem para todos os mundos, dá para editar à mão):**
  - valores: `config/golemmancy/values.json`, só o que mudou (`"golem.straw_golem.carry": 6`). Depois de editar à mão, `/golemmancy dev reload` relê o arquivo;
  - receitas: `config/golemmancy/datapack/`, um pacote de dados sempre ligado, por cima do mod. Receita alterada ou desativada fica no mesmo caminho da original (`data/golemmancy/recipe/...`); a desativada leva a condição `neoforge:false`. Receita nova fica em `data/golemmancy_dev/recipe/<nome>.json`. Restaurar apaga o arquivo.
- **Processos das estruturas em dados (31/12/2026, regra do autor: nada de processo fixo no código).** Os processos da Suqueira, Decantador, Eletrificador, Cultivador de Cérebros, Processador de Madeira, Farm Aquática e Armadilha são receitas JSON em `data/golemmancy/recipe/<tipo>/` (`juicing`, `decanting`, `electrifying`, `brain_cultivation`, `wood_processing`, `aquatic_catch`, `trap_loot`). Os números padrão são os mesmos de antes.
  - Um datapack (ou o editor) pode mudar, desligar ou criar processos; a tela da estrutura, o JEI e o editor mostram o que está nos dados.
  - A ordem dos processos na tela segue o nome do arquivo (os do mod começam com número). No Processador de Madeira vale o primeiro processo do modo que aceita o tronco: os de uma madeira específica vêm antes dos de "qualquer tronco".
  - O Fornão usa as receitas de fornalha do Minecraft (aba Fornalha).
- **O resto da progressão também em dados (31/12/2026).** Tudo editável por datapack, com os mesmos números de antes:

  | O quê | Arquivo |
  |---|---|
  | Que bloco desperta que golem, e com que item | etiquetas de blocos `tags/block/awakening/<item>/<golem>.json` (ex.: `awakening/straw_hat/straw_golem` = feno; `awakening/awakening_core/wood_golem` = `#minecraft:logs`) |
  | Números das peças (nível de cérebro, carga, armadura, corda) | `data_maps/item/part_stats.json` |
  | Multiplicadores de cada golem (estruturas, líquidos, mineração, combate) | `data_maps/entity_type/golem_speed.json` |
  | Bônus de um golem numa estrutura (ex.: cobre no Eletrificador ×1,25) | `data_maps/entity_type/station_speed.json` |
  | Quem opera a Montadora e a Montadora da Golem Mãe | etiquetas `tags/entity_type/operates/<estrutura>.json` |
  | Ramos de pesquisa (cor, ordem, golem pesquisador) | `golemmancy_research_branch/<ramo>.json` |
  | Projetos de pesquisa (posição, pré-requisitos, amostras, tempo, suco, bônus, o que libera) | `golemmancy_research/<projeto>.json` |
  | Objetivos da aba Progresso do Livro (era, coluna, pré-requisitos, ícone, gatilhos) | `golemmancy_progress/<objetivo>.json` |
  | Martelo de Golem: que bloco vira que bloco | receitas `recipe/hammering/` |
  | Peneira de Golem: o que cada bloco dá, com chance e quantidade | receitas `recipe/sieving/` (uma por item; `chance` de 0 a 1, `min` e a quantidade do resultado) |
  | Pesca do golem com Vara | receitas `recipe/golem_fishing/` (sorteio pelo `weight`) |
  | Habitat de borboletas: que flores atraem que borboleta | receitas `recipe/butterfly_habitat/` + etiquetas `tags/item/butterfly_flowers/<cor>.json`; cada flor conta para a 1ª receita que a aceita, vence a com mais flores, e sem flores contadas vale a última |
  | Estágios da Montadora da Golem Mãe (2 itens + líquido ou RF), na ordem dos arquivos | receitas `recipe/mother_stage/` (quantos arquivos, tantos estágios) |
  | Que item conserta que golem, e quanto | `data_maps/entity_type/golem_repair.json` |
  | Catalisadores do Portal Dimensional | etiqueta `tags/item/portal_catalysts.json` |
  | O que os Blobs de carne soltam (por nível, mais o extra dos Blobs grandes) | tabelas de saque `loot_table/entities/flesh_blob/tier_1..3.json` e `big_bonus.json` |
  | Catalisadores da Montadora (acelerar; deixar Vigoroso) | etiquetas `tags/item/assembler/speed_catalysts.json` e `vigor_catalysts.json` |
  | Tempo de trabalho e gastos dos bônus de cada estrutura (RF, mB; níveis do Portal; RF entre dimensões; Nether e End da Armadilha; raio do Eletrificador) | campo `"settings"` do arquivo da forma, em `golemmancy_multiblock/<estrutura>.json` (ex.: `"work_ticks": 90`, `"energy_boost_rf": 300`, `"tier2_rf": 1000`) |

  - Os ramos, projetos e objetivos vão do servidor para o cliente ao entrar no mundo e a cada `/reload` (o Livro e a Bancada mostram o que está nos dados).
  - A trava de uma estrutura ou golem fica no projeto que a libera (`"unlocks": {"structures": [...], "golems": [...]}`).
  - A ordem dos projetos (`order`) importa: a Bancada guarda o número do projeto escolhido.
  - Martelo, Peneira, pesca, borboletas e estágios da Mãe ganharam abas no JEI (lidas dos dados) e no editor de receitas do `/golemmancy dev`.
  - O Carregador passou a aceitar no porto todo item que conserta algum golem. Antes a lista do código tinha esquecido os golems de pedra e de ferro (pedra, ardósia, tijolos de pedra, ferro).
- **Página "Progressão" no `/golemmancy dev` (31/12/2026).** Terceira página, ao lado de Valores e Receitas, com 4 abas: projetos de pesquisa, objetivos do Livro, números das peças e multiplicadores dos golems.
  - À esquerda, a lista com busca (dourado = mudado, azul = novo); à direita, um campo por valor, com o original do mod em cinza.
  - Listas vão separadas por vírgula; amostras como `item*quantidade`. Campo vazio = vale o padrão (aparece em cinza no campo).
  - **Salvar** confere o arquivo (projeto com ramo que não existe, ícone que não existe… são recusados) e recarrega os dados; **Restaurar** volta ao original do mod.
  - **+ Novo** cria um projeto ou objetivo com o nome digitado, copiando o escolhido.
  - Tudo fica no mesmo pacote do desenvolvedor das receitas (`config/golemmancy/datapack`). Nas peças e golems, o arquivo guarda só o que mudou.

