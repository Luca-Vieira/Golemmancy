# Golemmancy — Plano geral

Tudo o que foi pensado no planejamento, organizado por tema.
- O que **já existe no jogo** continua descrito no [`DESIGN.md`](DESIGN.md).
- As **dúvidas em aberto** ficam em [`DUVIDAS.md`](DUVIDAS.md), numeradas. Aqui elas aparecem como **(D12)**.

Legenda: ✅ decidido · 💡 sugestão minha, ainda não aprovada · 🔨 já existe no jogo

---

## 1. Visão

- ✅ Um mod de **golems modulares** que automatizam a base.
- ✅ **Foco da progressão:**
  - deixar **boa parte dos itens passivos**;
  - **pesquisar novas tecnologias**;
  - construir a **Golem Mãe**, o objetivo final.
- ✅ **Inspiração de fábrica no estilo Satisfactory:**
  - o foco é a **variedade de linhas de produção e de máquinas**;
  - cada estrutura de crafting tem uma **receita designada**;
  - os upgrades existem, mas não são o centro.
- ✅ **Os golems fazem todo o transporte e a interação.** O mod não tem canos, esteiras nem funis próprios.
- ✅ **O armazenamento precisa ser fácil de acessar.** Quanto mais fácil, melhor: é o que evita o mod ficar maçante.
- ✅ Texturas do próprio Minecraft sempre que der.
- ✅ **Desempenho é prioridade:** o mundo vai ter muitos golems ao mesmo tempo.
- ✅ No futuro, tudo **extensível pelo KubeJS**. Por isso, sempre que possível, tudo é **definido por dados**.

---

## 2. Regras gerais

1. ✅ **Cheio = parar e esperar.** Quando o inventário, o tanque, o destino ou a estrutura enche, o golem **para e espera**. 🔨 Já vale para itens: com o destino cheio, o golem nem sai para buscar.
   - **Líquidos nunca são derramados.**
   - Itens nunca são derrubados para o golem continuar trabalhando.
2. ✅ **O modo simples está sempre disponível em tudo:** filtros, caminhos, ordens e distribuição.
   - O modo complexo é um extra; o simples nunca some e nunca exige upgrade.
3. ✅ **Comportamento com mais de um passo, ou mais avançado, exige cérebro** (simples ou avançado).
   - Só com o chapéu de palha + peça, o golem faz tarefas de um passo só.
4. ✅ **Para onde vai o que o golem produz:**
   - a maioria das peças que mexem com itens tem um **pequeno inventário interno** (D99);
   - os **golems coletores** continuam existindo para o que cai no chão (ex.: árvore derrubada);
   - líquidos ficam no balde ou tanque; quando enchem, o golem para.
5. ✅ **Golems respeitam a área atribuída, mas não travam** em alvos que estão dentro dela e são inalcançáveis (ex.: um animal de outro curral).
   - 💡 O golem marca o alvo como "inalcançável" por um tempo e passa para o próximo. (D105)
6. ✅ **Toda estrutura depende de um golem atribuído** para funcionar.
7. ✅ **Golem sem ordens fica no posto** e não passeia 🔨.
8. ✅ **Só golems abastecem as estruturas do mod.**
   - Exceção: as **caixas de engrenagens compatíveis com o Create** levam rotação até as estações de carregamento.
9. ✅ **Golems mexem em qualquer inventário:** baús, barris e máquinas de outros mods.

---

## 3. Golems

### 3.1 Materiais

| Material | Especialidade | Observações |
|---|---|---|
| **Palha** 🔨 | Começo de jogo: plantar, regar e levar pouco | Poucos upgrades; cérebro até o simples |
| **Madeira** 🔨 | Fazendas e coleta | Também faz **pesquisas de plantação** |
| **Argila** | Produção e pesquisa | Opera estruturas e a bancada de pesquisa |
| **Cobre** | Energia, manutenção e líquidos | Também faz **pesquisas de líquidos** |
| **Pedra** | Mineração e calor | Picareta, pá, lava; trabalha nas mineradoras |
| **Ferro** | Versão eficiente da argila; combate | Também faz **pesquisas de combate**; opera a montadora |
| **Lã** ✅ 🔨 | **Só** o sistema de inventários e o transporte de energia | Balão com bracinhos, **voa** (seção 3.6) |

- ✅ O **golem balão** do transporte distante é parecido com o golem de lã (seção 8.5).

### 3.2 Encaixes de peças 🔨

- **Cabeça** (cérebro), **braços** (um par igual), **pernas** e **coração** (1 a 3, varia por material).
- ✅ **Exceção do combate:** golems com peças de combate têm **dois encaixes de braço**, a **mão principal** e a **mão secundária**. Os outros golems continuam com o "par igual".

### 3.3 Cérebros

| Nível | O que faz |
|---|---|
| **Chapéu de palha** 🔨 | Tarefas de **um passo** com a peça certa |
| **Cérebro simples** | Tarefas com vários passos; colocar, quebrar e interagir (versão geral); seguir caminho; vários pontos |
| **Cérebro avançado** | Tudo do simples + transporte avançado, mobs, combate e **programação avançada** (seção 4.7) |

- ✅ O cérebro também define o **tamanho máximo da área** que pode ser atribuída ao golem.
- ✅ Na pesquisa, os golems precisam de **inteligência** (cérebro) para usar os itens e fazer a pesquisa avançar.

### 3.4 Peças de braço

| Peça | Função |
|---|---|
| Cesto de bambu 🔨 | +8 itens por viagem |
| **Colocador de blocos** | Coloca um bloco. Se o lugar estiver ocupado, devolve o item à entrada e espera |
| **Colocador avançado** | Vários blocos designados (ex.: mudas em posições escolhidas) |
| **Quebrador de blocos** | Quebra um bloco |
| **Plantador** 🔨 (= a antiga enxada) | Ara, planta e colhe plantas, cana, cacto e outros cultiváveis (seção 7) |
| **Machado** 🔨 | Derruba a **árvore inteira** de uma vez, não bloco por bloco. **Não replanta** (D106) |
| **Regador** | Acelera o crescimento. **Só ele usa farinha de osso.** Aceita **upgrade de tanque**: com **suco**, acelera mais e gasta menos |
| Tesoura | Tosquia lã |
| Balde de madeira | Água e leite. Sem o upgrade de tanque, o leite sai em **baldes** e o golem precisa depositar num tanque |
| **Cesto de ração** | Reproduz animais |
| **Cutelo** | Abate animais, com condições |
| **Cata-insetos** | Trabalha no habitat de borboletas |
| **Peneira** | Peneira um bloco e tira itens sorteados |
| **Martelo** | Transforma blocos (pedregulho → cascalho → areia) |
| **Chave inglesa** | Opera a **bomba de suco** |
| Picaretas **em níveis** | Operam as mineradoras |
| Pá, balde de ferro, vara de pesca | Cavar, lava, pescar |
| Luvas de forno, luvas de couro, pena e tinteiro, mãos hábeis | Operar estruturas e pesquisar (D38) |
| **Combate:** espadas, escudos, lanças, bestas, lança-chamas | Mão principal + mão secundária. Combinações: lança + escudo, espada + espada, espada + escudo |
| Tanque de líquido, carregador | Levar fluido, recarregar golems |

### 3.5 Peças de coração e pernas

- **Coração:**
  - barril (inventário interno), tanque, armadura 🔨, eficiência, energia;
  - ✅ **baterias** maiores;
  - ✅ **motor a combustão** (a itens ou líquidos): o golem gera a própria energia. Mas as estações de carregamento são **mais eficientes** e dispensam dar combustível para cada golem;
  - ✅ **aspirador de pó**: puxa itens até o golem e **aumenta a área de coleta**;
  - explosão de gelo.
- **Pernas:** pés, rodas, pistões, boia.

### 3.6 Golem de lã

- 🔨 **Já existe:** nasce com o **chapéu de palha sobre dois blocos de lã** empilhados (qualquer cor), ou pelo ovo gerador.
  - Entra numa rede com a Batuta (modo rota, clique na interface); a altura de cruzeiro se marca no modo **altura**.
  - Carrega 16 itens (o cesto soma mais 8). Só o jogador (e o /kill) consegue feri-lo; não cai.
  - Voo em linha reta: sobe, cruza e desce no conector. Se um teto impede a subida, cruza logo abaixo dele; se uma parede bloqueia, sobe mais. Preso por muito tempo, desiste e tenta outro lugar.
  - Ainda falta: transportar energia (vem com as baterias) e desviar de obstáculos complicados (hoje ele só sobe ou passa por baixo).

### 3.7 Golem de madeira

- 🔨 **Já existe:** nasce com o **chapéu de palha sobre dois troncos** empilhados (qualquer madeira), ou pelo ovo gerador.
  - Alto e fino, tipo tronco: vida 20, carrega 12 itens, tem pernas e 2 corações, aceita todos os cérebros.
  - Com o **Plantador**, cuida de uma plantação como o golem de palha; com o **Machado**, derruba árvores (seção 7). Os braços são um par só: é um ou outro.
- ✅ Balão com bracinhos, que **voa**.
- ✅ Serve **só** para:
  - alimentar o **sistema de inventários** (seção 8.6);
  - **levar energia** entre os upgrades de energia, em quantidade considerável por viagem.
- ✅ **Upgrades:** só para **carregar mais itens** por viagem e **baterias maiores**.
- ✅ Não é atacado e não cai.
- ✅ **Voo em altura de cruzeiro**, marcada pelo jogador para cada rede com a Batuta.
  - Ele só desce para chegar nos conectores.
  - Desvia livremente quando não há caminho óbvio.
- ✅ Deve aparecer **o mais cedo possível**, junto com o armazenamento. (D107)

### 3.7 Ferramentas do jogador

| Ferramenta | Função |
|---|---|
| **Batuta** 🔨 | Seleciona golems; marca entradas (azul) e saídas (laranja), pontos de caminho e alturas de cruzeiro; edita filtros; liga estações distantes; **copia e cola configurações** (D94) |
| **Varinha de recolher** ✅ | Transforma o golem num **item que guarda tudo** (peças, carga, ordens). Ao ser colocado, ele volta igual |
| **Cadeira de controle** ✅ (bloco) | O jogador senta e **controla um golem** em qualquer situação. Alcance razoável. Era avançada |
| **Detector de chunks** ✅ | Mostra se a chunk tem suco, lava ou é rica em minérios |

---

## 4. Ordens e logística

### 4.1 Comportamentos básicos

- ✅ **Colocar e quebrar blocos** estão disponíveis logo no começo, numa versão simples.
- ✅ **Interagir** inclui as duas coisas:
  - usar itens em blocos;
  - mexer em alavancas, botões e portas.
- ✅ Exemplo de comportamento avançado: usar um balde num bloco vazio onde está uma vaca enche o balde de leite.

### 4.2 Pontos e distribuição

- 🔨 Pontos de **entrada (azul)** e **saída (laranja)**, marcados com a Batuta.
- 🔨 **A Batuta tem modos**, trocados com **Shift + rodinha do mouse** (o nome do modo aparece no nome do item):
  - **Rota:** clique = coleta; Shift + clique = entrega; clique num controlador = operador.
  - **Filtro:** clique num ponto do golem (coleta **ou** entrega) abre o filtro daquele ponto.
  - **Altura:** com um golem de lã selecionado, clique num bloco: a rede dele passa a voar naquela altura.
  - 🔨 **Área (centro + raio):** clique num bloco: ele vira o **centro** da área do golem, com o **maior raio** que o cérebro aguenta (chapéu de palha: raio 4 = 9 × 9; cérebros melhores: raio 7 = 15 × 15). **Clicar de novo no mesmo centro diminui o raio** (do 1 volta ao máximo). Agachado + clique tira a área. A área vai de um bloco abaixo a dois acima do centro e aparece contornada em verde.
  - Com um golem de lã selecionado, o modo rota liga o golem a uma **interface** (a rede onde ele trabalha).
  - Prateleiras não têm operador: no modo rota, o controlador delas é um ponto de coleta ou entrega como um baú.
- 🔨 **O mesmo bloco não pode ser coleta e entrega** do mesmo golem (a Batuta recusa e avisa).
- 🔨 **Clique esquerdo com a Batuta limpa a seleção.** A Batuta não quebra blocos nem bate.
- ✅ **O modo complexo de distribuição vem sempre liberado.** Ele tem:
  - rodízio, mais próximo, mais distante, aleatório;
  - **prioridade** (encher um destino antes do próximo);
  - **divisão por porcentagem**.

### 4.3 Filtros

- 🔨 **Já existe (versão simples):** no **modo filtro** da Batuta, clique num ponto do golem (coleta ou entrega) para abrir o filtro dele.
  - Lista de permitidos ou de bloqueados; lista vazia = tudo passa.
  - Quantidade: livre, por viagem, "deixar X na origem" (no ponto de coleta) ou "manter X no destino" (no ponto de entrega).
  - 💡 Golem sem cérebro usa 3 espaços da lista; com cérebro, 9.
  - Por enquanto compara só o item. Encantamento, durabilidade, nome e grupo vêm com os golems avançados.
- 🔨 **Transporte inteligente:**
  - o golem só pega o que o destino aceita e só quanto cabe lá (ex.: um Fornão fazendo ferro só recebe minério de ferro e combustível);
  - se a ordem mudar e a carga não servir mais ao destino, ele devolve à origem.
- ✅ Lista de permitidos e de bloqueados.
- ✅ **Quantidade X**, em três opções:
  - levar X por viagem;
  - manter X no destino;
  - deixar X na origem.
- ✅ **Informações do item:** encantamento, durabilidade, nome, grupo (tag).
- ✅ Valem para itens e líquidos.
- ✅ O **filtro fica em cada ponto** e é editado pela Batuta (clicar no ponto abre a tela).
- ✅ Os **golems iniciais têm filtros simples**, com **poucos itens** na lista. Os avançados vêm depois.

### 4.4 Caminhos

- ✅ **Bloco de caminho:** cada golem pode ter o seu, escolhido **na tela do golem**.
- ✅ **Pontos de caminho:** marcados com um modo da Batuta.
- ✅ Se o caminho estiver bloqueado, o golem **desvia**.

### 4.5 Coleta de itens do chão

- ✅ A **maioria dos golems** pode receber a atribuição de coleta:
  - uma área de coleta, com o ponto marcado no **centro**;
  - um ponto de depósito.
- ✅ Filtro de coleta por área, importante quando áreas se cruzam.
- ✅ **Coleta manual** no começo: o golem anda até o item.
- ✅ O **aspirador** aumenta a área de coleta. O **cérebro** aumenta o tamanho máximo da área que pode ser atribuída.
- ✅ **Itens reservados:** cada item fica reservado para o primeiro golem que for buscá-lo.
  - 💡 Sobre o custo: a reserva é só uma anotação no item ("este é do golem X"). Custa praticamente nada, e **economiza** processamento, porque evita dois golems calculando caminho para o mesmo item.
- 💡 A área tem tamanho máximo, e o golem procura itens de tempos em tempos, não a cada tick.

### 4.6 Copiar e colar configurações

- ✅ **Copiar a configuração de um golem**, **salvar** e **colar em outros**.
- ✅ Vale também para o **comportamento avançado** (seção 4.7).
- 💡 A configuração inclui:
  - pontos de entrada e saída;
  - filtros;
  - áreas;
  - bloco e pontos de caminho;
  - modo de distribuição;
  - programa avançado.
- 💡 Salvar num item (ex.: um **cartão de configuração**) permite guardar várias configurações num baú e reaproveitar. (D94)

### 4.7 Programação avançada ("sistema completo")

- ✅ O golem segue uma **sequência de passos** que inclui **trocar as próprias peças**. Exemplo:
  1. pegar um upgrade;
  2. fazer uma tarefa;
  3. guardar o upgrade atual;
  4. pegar outro upgrade;
  5. fazer outra tarefa.
- Liga com as **runas de ordem e de condição** do `DESIGN.md` 10 (sistema complexo).
- ✅ **Como montar a sequência:**
  - **modo simples:** uma **lista de passos** numa tela (passo 1, passo 2...);
  - **modo complexo:** as **runas**, com blocos de ordem e de condição conectados.
- ✅ As peças reservas ficam num **baú marcado** como "armário de peças".
- ✅ Precisa do **cérebro avançado**.

---

## 5. Receitas no mundo

✅ **Dois tipos separados**, os dois definidos por dados. Novos casos podem ser adicionados com facilidade.
- O mais trabalhoso é a **animação** de cada caso. (D104)

### 5.1 Habitat (estrutura + condições)

**Farm de borboletas:**

| Campo | Valor |
|---|---|
| Bloco central | **Bloco de açúcar** (bloco novo; receita: 9 açúcares) |
| Terreno | Plano |
| Blocos auxiliares | Flores, com um mínimo em volta |
| Limite | **1 por chunk** |
| Área | Grande: o golem anda aleatoriamente e pula |
| Peça exigida | **Cata-insetos** |
| Gasto | O açúcar **some depois de X borboletas** (quantidade generosa); outro golem repõe |
| Resultado | **Borboletas**, ingrediente de vários craftings (D29) |
| Visual | Só partículas; não são criaturas |

- ✅ **Tipos de borboleta diferentes** conforme as flores em volta. Isso dá receitas que pedem borboletas específicas.
- ✅ Se uma condição deixa de valer (alguém quebra as flores), o golem **para e espera**, e a Batuta mostra o motivo.
- ✅ **Haverá outros habitats** além das borboletas.

### 5.2 Processamento de bloco (um bloco + peça)

- ✅ Um golem com a peça certa é atribuído a **um bloco** e sempre trabalha nele.
- ✅ **Dois tipos de resultado:**
  1. **transformar o bloco no lugar** (martelo: pedregulho → cascalho);
  2. **quebrar o bloco em itens** (peneira: itens sorteados, guardados no inventário interno do golem).
- ✅ **Transformações em sequência:** a atribuição tem a opção **Continuar** (segue enquanto houver receita) ou **Esperar** (para no primeiro passo).
- O que cada bloco dá e quanto tempo leva será definido nas fichas. (D30)

---

## 6. Animais

- ✅ Peças: **cesto de ração** (reproduzir), **balde** (leite), **tesoura** (lã) e **cutelo** (abater).
- ✅ Cada tarefa precisa de:
  - uma **área atribuída**;
  - um **baú de entrada** (ex.: a comida para reproduzir);
  - um **baú de depósito**.
- ✅ **Condições de área:**
  - manter pelo menos N animais (ou uma porcentagem, como "metade");
  - só adultos;
  - só uma espécie;
  - animais com etiqueta de nome nunca são abatidos.
- ✅ **Reprodução sempre com teto:** o reprodutor para quando a área chega a N animais.
- ✅ **Cérebro:** leite, lã e reproduzir funcionam com chapéu + peça. O **abate com condições** precisa do cérebro simples.
- ✅ **Abate só de animais de fazenda.** A lista fica por dados, para modpacks mudarem.
- ✅ **Leite:**
  - com o upgrade de tanque, vira líquido;
  - sem ele, sai em baldes, e o golem precisa depositar num tanque.

---

## 7. Plantação

- 🔨 **Já existe (era 1, golem de palha):** Plantador nos braços + área marcada no **modo Área** da Batuta.
  - O golem **colhe** o que está maduro e **replanta na hora** com a semente da própria colheita.
  - Lugares vazios: **ara** a terra (terra e grama) e **planta**, lembrando o que havia em cada lugar.
  - Sem sementes na carga, busca no ponto de **coleta** (azul); o filtro desse ponto escolhe a semente. Ele confere o baú de longe antes de ir.
  - Leva a colheita ao ponto de **entrega** (laranja) quando a carga enche ou o serviço acaba. As sementes que ainda vão ser plantadas ficam com ele.
  - Carrega vários tipos de item ao mesmo tempo (trigo + sementes), até a capacidade dele (8; 16 com o cesto).
  - Golems **não pisoteiam** a terra arada.
  - Fica ao lado da planta para trabalhar; lugares que não alcança são pulados até a próxima olhada na área.
  - Sementes aceitas: as do jogo (trigo, cenoura, batata, beterraba, abóbora, melancia, fungo do Nether...) e o que estiver na etiqueta `golemmancy:plantable` (para outros mods e o KubeJS).
  - **Mudas** também: o Plantador planta muda na terra ou na grama **sem arar** (e nunca na terra arada). Mudas vêm do baú de coleta, como as sementes.
  - Desempenho: olha a área a cada ~4 s; parado esperando a plantação crescer, custa ~2,5–4 µs por tick (150 golems: ~0,4–0,6 ms por tick).
- 🔨 **Já existe (golem de madeira + Machado):** área marcada no modo Área da Batuta e ponto de **entrega** (laranja).
  - Derruba a **árvore inteira** de uma vez: troncos e folhas. Tudo o que sai (troncos, mudas, gravetos, maçãs) vai para o **inventário de árvores** do golem, separado da carga, com **64 itens**: uma árvore comum vai numa viagem só.
  - Árvore grande demais: o resto fica **guardado no toco** (sem itens no chão) e o golem volta para buscar em mais viagens.
  - Só derruba **árvores de verdade**: tronco sobre terra com **folhas naturais** em cima. Pilares e casas de tronco (e folhas colocadas pelo jogador) ficam de pé.
  - **Não replanta:** as mudas vão para o baú; um golem com o Plantador as planta.
  - Desempenho: parado numa área sem árvores, ~3–4 µs por tick, igual ao plantador parado.
- ✅ O **plantador** (antiga enxada) ara, planta e colhe plantas, cana, cacto e outros cultiváveis.
- ✅ **Árvores, duas formas** que convivem:
  - **modo simples:** plantador, com o jogador deixando livres só os blocos espaçados;
  - **modo complexo:** colocador avançado, com vários blocos designados.
- ✅ **Derrubar árvores:** o **machado** derruba a **árvore inteira** de uma vez e **não replanta**. O plantador replanta.
- ✅ **Farinha de osso:** só o **regador** usa.
  - Com o **upgrade de tanque cheio de suco**, ele acelera mais o crescimento e de forma mais eficiente.
- ✅ **Regras de colheita por tipo:**

| Planta | Colhe | Deixa |
|---|---|---|
| Trigo, cenoura, batata, beterraba | Madura | Replanta |
| Cana, cacto, bambu | Os blocos de cima | A base |
| Melancia, abóbora | O fruto | O caule |
| Arbustos de frutas | As frutas | O arbusto |
| Fungo do Nether, cacau | Maduro | Replanta |

- 💡 A lista de cultiváveis é por dados. (🔨 em parte: a etiqueta `golemmancy:plantable` para sementes.)
- 🔨 O golem lembra onde plantou e confere a área de tempos em tempos.

---

## 8. Estruturas

- ✅ **Só existe um tipo de cada estrutura**, sempre multibloco. **Não há versões pequenas.**
  - Elas melhoram com upgrades, mas o foco é a **variedade de máquinas e de linhas de produção**.
- ✅ O jogador desenha as estruturas com a **esquemática do Create** (`run/schematics/<nome>.nbt`).
- ✅ Entrada e saída pelos **portos de golem**.
- ✅ **Toda estrutura precisa de um golem atribuído.**
- Ainda falta definir o operador de cada estrutura (material e peça); isso entra nas fichas. (D38)

### 8.0 Como as estruturas funcionam 🔨

Já existe no jogo, com o **Fornão** como primeira estrutura (forma provisória).

- 🔨 **A forma vem de um arquivo de dados:** `data/<mod>/golemmancy_multiblock/<nome>.json`. Dá para escrever:
  - um desenho em texto (camadas de baixo para cima);
  - ou apontar para uma **esquemática do Create** (`"schematic": "golemmancy:nome"`, lendo `golemmancy_multiblock/nome.nbt`).
  - Um modpack (ou o KubeJS) pode trocar qualquer forma.
- 🔨 **Montar:** constrói-se a forma e clica-se no controlador com a mão vazia (ou ele monta sozinho ao ser colocado por último).
  - Se faltar algo, ele avisa qual bloco e onde.
  - Funciona virado para qualquer um dos 4 lados.
- 🔨 **Ajudas para construir:**
  - ✅ **A base de toda estrutura fica no nível do chão.** Ao colocar o controlador, ele sobe sozinho o necessário (no Fornão, 1 bloco), sem precisar de bloco de apoio.
    - Exceção: se a estrutura já estiver construída em volta do buraco do controlador, ele fica no buraco.
  - **Silhueta:** segurando um controlador, aparecem em branco as **arestas** do espaço que a estrutura vai ocupar, com a frente virada para você.
    - Azul = onde vão os portos.
    - Vermelho = bloco no caminho.
    - Verde = bloco que já está certo.
  - **Destaques:** clicar num controlador incompleto destaca (com as arestas, piscando) por 15 segundos o que falta.
    - Amarelo = bloco faltando.
    - Azul = porto faltando.
    - Vermelho = bloco no caminho.
  - **Construir sozinho:** **Shift + clique** com a mão vazia no controlador preenche os lugares vazios com os blocos do inventário (de graça no criativo) e depois tenta montar.
    - Blocos no caminho não são quebrados.
    - Se faltar item, a mensagem diz quais e quantos.
- 🔨 **Montada:** os blocos da casca viram "peças" que continuam com a mesma cara. Quebrar qualquer bloco desmonta tudo, e os outros voltam a ser os blocos originais.
- 🔨 **Modelo montado (Blockbench):** a estrutura pode ganhar um modelo único que aparece quando ela monta.
  - A casca e o controlador ficam invisíveis; os portos continuam aparecendo.
  - Sem modelo, ela fica com a cara dos blocos originais.
  - Como fazer o modelo:
    - no Blockbench, faça a máquina **centrada** no bloco do meio e **com a frente para o norte**;
    - salve em `assets/golemmancy/models/block/formed/<nome>.json`;
    - no arquivo da forma, coloque `"formed_model": true`.
  - O Minecraft só aceita modelos de até 3 blocos. Para máquinas maiores, faça em tamanho reduzido e use `"formed_model": {"model": "...", "scale": 2}`.
  - O modelo entra no desenho normal do mundo e não pesa a cada quadro.
  - Já existe um modelo de exemplo do Fornão (`block/formed/great_furnace`), desligado. Para ver, troque `"formed_model": false` por `true` em `data/golemmancy/golemmancy_multiblock/great_furnace.json`.
- 🔨 **Portos de golem:** entrada e saída dos itens.
  - Só respondem a golems: funis e canos não conseguem pôr nem tirar nada. Isso cumpre a regra "só golems abastecem".
- 💡 **Animações por estação e upgrade:** possíveis com a biblioteca GeckoLib (animações feitas no próprio Blockbench). A parte parada do modelo continua no desenho normal do mundo; só a parte animada é desenhada a cada quadro, e só perto do jogador. O plano completo está em [`ANIMACOES.md`](ANIMACOES.md).
- 🔨 **Porto de upgrade:** bloco já existe (receita: graveto, mesa de ferraria, graveto) para usar nas formas das estruturas. Por enquanto é só um bloco da casca; a função (receber upgrades) vem depois.
- 🔨 **Operador:** clique no controlador com a Batuta (com um golem selecionado) para atribuir; com Shift, remove.
  - O operador vai para a frente do controlador e fica ali.
  - A estrutura só trabalha com ele **no posto, com cérebro e com a peça certa** (no Fornão, as **luvas de forno**).
  - A tela mostra o estado: "sem operador", "peça errada", "sem receita", "sem combustível", "saída cheia"...
- 🔨 **Fornão:**
  - 3 entradas, 1 combustível, 3 saídas;
  - usa as receitas da fornalha comum, com o dobro da velocidade;
  - **receita designada:** clique no espaço dourado com o item;
  - botão de **crafting livre**.

### 8.1 Chunks especiais

| Tipo de chunk | Estruturas | Limite por chunk |
|---|---|---|
| **Com suco** | Bomba de suco | 1 |
| **Com lava** ✅ | Bomba de lava | 2 |
| **Rica em minérios** | Mineradoras | **4 de cada nível** |

- ✅ Essas chunks **não podem ser raras** e **duram para sempre**.
- ✅ Uma chunk pode ser de **mais de um tipo** ao mesmo tempo.
- ✅ O tipo é uma propriedade escondida, sorteada pela semente do mundo. O **detector** mostra o tipo. Frequência de partida: 1 em cada 3 a 4 chunks. (D92)
- ✅ **"Rica em minérios" é genérico, por nível:**
  - a mineradora inicial dá **todos os minérios básicos**;
  - a média, **todos os médios**;
  - a avançada, **todos os avançados**;
  - sempre por chance (ex.: 15% ferro, 25% cobre...). O balanceamento será feito depois. (D40)
- ✅ A **bomba d'água** não tem limite e funciona em qualquer lugar.

### 8.2 Crafting nas estruturas

- ✅ **Cada estrutura de crafting tem uma receita designada**, no estilo Satisfactory: o jogador escolhe o que ela faz, e ela só faz aquilo.
- ✅ **Botão "crafting livre":** com ele ligado, a estrutura faz **qualquer receita** que combine com os itens que recebeu.
- Dúvida: o que acontece quando os itens servem para mais de uma receita. (D97)

### 8.3 Todas as estruturas

| Estrutura | Entra | Sai | Observações |
|---|---|---|---|
| **Bomba de suco** | — | Suco, sem fim | Operada com **chave inglesa** |
| **Bomba d'água** | — | Água, sem fim | Sem limite |
| **Bomba de lava** | — | Lava, sem fim | Só em chunk com lava, 2 por chunk |
| **Mineradora inicial** | — | Minérios básicos e pedras | Picareta |
| **Mineradora média** | Talvez itens ou líquidos | Minérios médios | Picareta melhor |
| **Mineradora avançada** | Talvez itens ou líquidos | Minérios avançados | **Upgrade do Nether**: gera recursos do Nether **no lugar** dos normais |
| **Farm aquática** | Talvez itens ou líquidos | Recursos do mar | |
| **Suqueira** | 2 líquidos, ou 1 a 4 itens diferentes | Sempre 1 líquido | |
| **Decantador** | **Líquido + itens** | Sempre 1 item | |
| **Eletrificador** | 1 ou mais itens | 1 ou mais itens | Acumula energia do upgrade de energia, da **chuva** e dos **raios** (que caem na ponta). Também **produz** energia: a que sobra vai para a base |
| **Processador de madeira** | Madeira | Itens processados | |
| **Fornão** | Combustível + item | Item cozido | Os upgrades de combustão, energia e líquido substituem o combustível |
| **Mobtrap** | Itens e líquidos | Itens e líquidos | Sem mobs de verdade: sorteia os drops, com uma **animação simples** |
| **Cultivador de cérebros** | Itens e líquidos | Cérebros | Mais eficiente ao lado da bancada de pesquisa |
| **Mesa avançada** | Itens da receita | Resultado | Receita designada; os golems colocam os itens e retiram o resultado. Upgrades de líquido e energia liberam receitas novas |
| **Montadora de golems** | Itens e líquidos | Golems e upgrades | Operada por golem de **ferro com mãos hábeis** |
| **Estações de carregamento** | Rotação ou energia | Golems recarregados **e consertados** | Para 1, 2 ou 3 golems. O **conserto gasta ingredientes** (D101) |
| **Gerador de energia** | Um golem **correndo dentro da roda** | Rotação; com upgrade, energia | O corredor gasta **menos energia** que os outros golems, mas ainda precisa recarregar. Um **pequeno estoque de rotação** segura a produção enquanto ele recarrega. Os upgrades aumentam a produção |
| **Estoques** | Itens, líquidos ou energia | — | Seção 8.7 |
| **Portal dimensional** | Itens, energia, líquidos | Blobs de carne | Seção 8.4 |
| **Transporte distante** | Itens, energia, líquidos | Entrega na estação ligada | Seção 8.5 |
| **Prateleiras** | Itens | Itens | Seção 8.6 |
| **Montador da Golem Mãe** | Itens e líquidos | A Golem Mãe | Seção 10 |

### 8.4 Portal dimensional

- ✅ Precisa de uma **área limpa em volta**, a arena, de **tamanho fixo**.
- ✅ Recebe **itens, energia e líquidos** e invoca **blobs de carne** de níveis diferentes.
  - O que decide o nível será discutido depois. (D47)
- ✅ **Só golems** matam os blobs, e os blobs **atacam os golems**.
- ✅ **Os blobs deixam:**
  - material para as peças de combate;
  - entradas para o montador da Golem Mãe;
  - itens para **linhas de produção mais específicas**.
- ✅ **Anti-lag aprovado:**
  1. limite de blobs vivos por portal; ao atingir o limite, o portal para;
  2. o blob que não morre a tempo derrete;
  3. os blobs ficam presos à arena, com IA simples;
  4. o portal só invoca se houver um golem lutador atribuído.
- ✅ **Substitui os "eventos de defesa"** do `DESIGN.md`.
- ✅ É o **ensaio da luta final**.

### 8.5 Estação de transporte distante

- ✅ Você define a **entrada ou saída** de itens, energia e líquidos, e ela entrega numa **estação ligada**.
- ✅ **Ligação:** pela Batuta ou por **endereço**. (D109)
- ✅ **Distribuição:** o modo simples liga um par de estações; o modo complexo, para várias, vem sempre liberado.
- ✅ **Golems balão:** o jogador **coloca golems balão dentro da estação**.
  - Mais balões fazem mais viagens ao mesmo tempo, até um **limite**.
  - O voo é só animação: nenhuma criatura viaja de verdade.
- ✅ **Entre dimensões:** funciona, com upgrades.
- ✅ **Destino longe de jogadores:** a carga chega mesmo assim e fica guardada até a área carregar.
- ✅ **Não é fim de jogo.** É lento, mas leva muitos itens de uma vez. Custo, tempo e era serão balanceados depois. (D56)

### 8.6 Armazenamento

🔨 **Já existe no jogo** (etapa 3): Prateleiras, Interface, Conector e golem de lã.
- **Prateleiras:** estrutura (forma provisória: parede 3×3 de estantes, controlador no meio, porto de golem embaixo). Guardam **216 montes**. A tela tem barra de busca (`@nome` busca pelo mod) e rolagem.
  - Clique pega um monte; botão direito pega um; Shift manda para o inventário; com item no cursor, guarda.
  - Desmontar não perde nada: os itens ficam no controlador.
- **Conector:** ao ser colocado, entra na rede da interface mais perto (até **32 blocos** em cada direção). O topo fica azul quando ligado. Clique nele mostra a rede.
  - **Direcional** (como o para-raios): gruda no bloco em que foi colocado e **só liga aquele bloco**. Os golems chegam pela frente dele.
  - Conta como inventário da rede: baús, barris, prateleiras (**por qualquer bloco delas**: porto, controlador ou estantes) e o que mais tiver inventário. Portos de outras estruturas (ex.: Fornão) ficam de fora.
  - Um baú com dois conectores, ou as duas metades de um baú grande, contam uma vez só.
  - **Tela do conector** (clique nele): mostra a rede, um **filtro de 27 itens** (permitir/bloquear; lista vazia = tudo; compara só o item) e a **prioridade** (−99 a 99; Shift muda de 10 em 10).
  - **Guardar:** a maior prioridade ganha; entre iguais, o inventário que já tem o item; senão, o primeiro com espaço. O filtro só vale para guardar: pedidos tiram de qualquer inventário.
- **Inventários encostados na interface** (baú, prateleiras por qualquer bloco...) entram na rede sem conector, e a **interface mesma** tira e guarda neles, sem golem (a cada meio segundo). É a única exceção ao "tudo passa pelas mãos dos golems". Se o inventário também tiver um conector, vale o filtro dele.
- **Interface:** três abas no topo da tela.
  - **Rede:** a lista mostra a rede inteira. Clicar num item **faz um pedido**; os golems de lã buscam e deixam na **saída**. Itens colocados na **entrada** são guardados pelos golems. O botão × cancela todos os pedidos.
  - **Crafting** (D61): a grade 3×3 recebe **só o desenho** da receita. Clicar num item da lista pega um **fantasma** no cursor; clicar (ou arrastar) na grade desenha ele ali; botão direito ou ESC solta. Shift + clique na lista põe no primeiro espaço livre. Com um item de verdade no cursor, clicar na grade também desenha; sem nada, apaga. O botão **"+" do JEI** desenha a receita (com Shift, já pede um monte); quando um espaço aceita vários itens, escolhe o que a rede tem mais. Clicar no resultado pede 1 crafting; Shift pede um monte. Os golems buscam os ingredientes, e a interface crafta e põe na saída. Pede só o que os ingredientes da rede permitem. Um crafting por vez (pedir de novo a mesma receita soma).
  - **Fila:** cada pedido, ingrediente, crafting e item sendo guardado, com quanto espera, quanto está a caminho e quantos golems estão nele. O × de uma linha cancela aquele pedido (o que já está com um golem chega mesmo assim).
- **Vários golems na mesma rede dividem o serviço:** quem pega um serviço fica com uma **reserva** (a parte do pedido, os itens do baú de origem, os itens da entrada). Outro golem só pega o que sobrou; um pedido grande é dividido entre vários. Entre os baús que têm o item, o golem vai no mais perto.
- Ainda falta: a interface de entrega (D96, sem resposta).
- 💡 **Ideia a elaborar — crafting automático por demanda:** com um golem delegado à interface, ela crafta sozinha o que for pedido e faltar. As receitas "ensinadas" ficam guardadas num bloco novo, encostado na interface. Detalhes (o que o golem faz, como ensinar, limites) ainda serão combinados.

| Peça | O que faz |
|---|---|
| **Prateleiras** (estrutura) | **Tamanho fixo e generoso.** O jogador abre e mexe, com **barra de busca** no topo. Para guardar mais, colocam-se várias ligadas ao sistema |
| **Interface** (bloco) | Mostra **todos os inventários conectados**, com grade de crafting. O crafting pede os ingredientes sozinho |
| **Conector** (bloco) | **Qualquer inventário** com um conector ao lado entra no sistema, dentro de um **alcance generoso** |
| **Interface de entrega** ✅ | Uma interface de itens manual. Os golems de lã **levam itens dela para o sistema** e **trazem itens do sistema para ela** (D96) |

- ✅ **Fluxo:** você pede um item, o golem de lã busca no conector e traz. Nada se teletransporta.
- ✅ **Guardar:** o item vai para a prateleira que já tem aquele item; se nenhuma tiver, para a primeira com espaço.

### 8.7 Estoques

✅ Dois tamanhos, para **itens**, **líquidos** e **energia**:

| Tamanho | Aceita |
|---|---|
| **Pequeno** | **Só 1 tipo**, em grande quantidade |
| **Grande** | **Até 4 tipos** |

- ✅ São **multiblocos**.
- ✅ **Estoques são para a produção:** guardam o que entra e o que sai das linhas, e são abastecidos por golems.
- ✅ **Prateleiras são para o jogador:** tela grande, com busca (seção 8.6).

---

## 9. Upgrades de estrutura e energia

### 9.1 Upgrades de estrutura

- ✅ Os upgrades são **estruturas adjacentes** à estrutura principal (D103):
  - **manivela**, **combustão**, **energia**, **líquidos** e **Nether** (só na mineradora avançada).
- ✅ **Só 1 upgrade por estrutura.**
  - Exceção: estruturas de crafting que aceitam líquidos, energia etc. Nelas cabem mais upgrades.
- ✅ **Um upgrade encostado em duas estruturas** funciona nas duas, com **metade da eficiência** em cada.
  - A manivela só pode ser ligada a uma estrutura.
- ✅ **Os golems abastecem os upgrades** diretamente (combustível, líquido).

| Upgrade | Depende de | Funções |
|---|---|---|
| **Manivela** | Um golem girando | **Aumenta a velocidade** da estrutura enquanto o golem gira |
| **Combustão** | Itens que queimam | Substitui o combustível do fornão |
| **Energia** | Energia | Substitui o combustível do fornão; libera receitas com energia; recebe ou distribui energia |
| **Líquidos** | Líquidos | Substitui o combustível do fornão; libera receitas com líquidos |
| **Nether** | ? | Mineradora avançada gera recursos do Nether |

### 9.2 Energia

- ✅ **A corda é a única energia dos golems.**
  - A **manivela** é a "corda" aplicada às estruturas.
  - A **rotação** é só a forma de levar a energia do gerador até as estações de carregamento.
- ✅ **Gerador de energia:** um golem fica **correndo dentro da roda**.
  - O corredor gasta **menos energia** que os outros golems, mas **ainda precisa recarregar**.
  - Um **pequeno estoque de rotação** no gerador segura a produção enquanto ele sai para recarregar.
  - Ele gera rotação para as estações de carregamento.
  - Com o upgrade de energia, gera energia para estruturas com upgrade de energia.
- ✅ Caixas de engrenagens **próprias**, que se conectam com as do Create.
- ✅ O **golem de lã** leva energia entre os upgrades de energia.
- ✅ O **eletrificador** também produz energia.
- ✅ **Estoques de energia**, pequenos e grandes (seção 8.7).
- ✅ Os golems também podem ter **baterias** e **motor a combustão** no coração. Mesmo assim, as estações são mais eficientes.

---

## 10. Objetivo final: a Golem Mãe

- ✅ **Montador da Golem Mãe:**
  - recebe itens e líquidos **sem parar**;
  - tem uma **barra de progresso por estágios** que **nunca cai**;
  - mostra a **construção gradual** dela dentro da estrutura.
- ✅ **Entradas:** uma de cada linha de produção:
  - suco;
  - minérios avançados e do Nether;
  - restos de blobs;
  - itens eletrificados;
  - líquidos da suqueira e itens do decantador;
  - borboletas;
  - cérebros avançados;
  - recursos do mar.
- ✅ **A luta:**
  - só golems podem matá-la;
  - ela **ataca todas as criaturas** por perto;
  - se os golems perderem, ela **volta para a estação** e você **perde parte do progresso**.
- ✅ **Lutadores limitados a X golems.** O foco é a estratégia e a composição desse pequeno exército.
- ✅ **O jogador na luta:**
  - pode **consertar** os golems;
  - pode **sentar numa cadeira de controle** e **controlar um golem** (seção 3.7).
- ✅ **Recompensa:** ela deixa **"Amor pelos filhos"**. (D90)
- ✅ **A Mãe é única.** (D91)

---

## 11. Progressão por pesquisa

### 11.1 Como a pesquisa funciona

1. ✅ **Cada tecnologia é um projeto** que pede **amostras** de itens e líquidos, entregues aos poucos pelos golems.
2. ✅ **Pesquisa em árvore:** uma tecnologia pede outras antes.
3. ✅ A árvore aparece num **livro**.
4. ✅ **Começo de jogo:**
   - uma **bancada simples** que o próprio **jogador** opera;
   - um **minigame**, além dos itens. (D102)
5. ✅ **Cada ramo de pesquisa pede um golem específico:**

| Ramo | Golem |
|---|---|
| Plantações | Madeira |
| Geral / produção | Argila |
| Líquidos | Cobre |
| Combate | Ferro |

6. ✅ Os golems pesquisadores precisam de **cérebro**.
7. ✅ **A Golem Mãe é a última etapa.**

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

---

## 12. O que muda no `DESIGN.md` quando o plano for aprovado

- **3 Materiais:** o golem de lã e os ramos de pesquisa por material.
- **Cadeira de controle** (bloco novo): o jogador senta e controla um golem em qualquer situação, com alcance limitado, na era avançada.
- **4 Encaixes:**
  - as peças novas;
  - a enxada vira plantador;
  - o machado derruba árvores inteiras;
  - o coração ganha aspirador, motor e baterias;
  - golems de combate com mão principal e mão secundária.
- **4.1 Cérebros:** a regra "um passo = chapéu; vários passos = cérebro"; o cérebro também define o tamanho da área.
- **5 Energia:** a corda como única energia dos golems, o gerador com roda (o corredor gasta menos, mas recarrega) e os estoques de energia.
- **6 Estações:** sem versões pequenas; receita designada + crafting livre; a lista nova de estruturas.
- **7 Logística:** a exceção das engrenagens; não derramar líquidos; o armazenamento.
- **8 Progressão:** a pesquisa em árvore, os ramos por material e as eras novas.
- **10 Ordens:** distribuição complexa sempre liberada, copiar e colar, programação avançada.
- **11 Minas:** trocar pelas mineradoras.
- **12 Eventos de defesa:** trocar pelo portal dimensional.
