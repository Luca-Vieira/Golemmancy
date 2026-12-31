# Golemmancy — Dúvidas respondidas

> Arquivo histórico com as suas respostas. Tudo já foi aplicado no `PLANO.md`. As dúvidas abertas estão em `DUVIDAS.md`.
>
> A rodada 1 está logo abaixo; as rodadas 2, 3 e 4 estão no fim do arquivo.

Cada dúvida tem um número (**D1**, **D2**...), que aparece no [`PLANO.md`](PLANO.md) junto ao assunto.

**Como responder:**
- Escreva a sua resposta depois de **Resposta:**.
- Para aceitar a minha sugestão (💡), basta escrever **ok**.
- Pode pular o que ainda não souber e responder aos poucos.
- ⭐ = mais importante: trava outras decisões.

---

## Regras gerais

### D1. Modo simples sempre disponível
A regra "o modo simples nunca some" vale para **tudo** no mod (filtros, caminhos, ordens, distribuição) ou **só para a distribuição**?
- 💡 Para tudo.

**Resposta:**
ok

### D2. ⭐ Para onde vai o que o golem produz
Isso vale para peneira, abate, lã, colheita e quebrar bloco. Usamos **uma regra única** para todos?
- 💡 Com **inventário interno** (barril), vai para dentro do golem e ele para quando enche. Sem barril, cai no chão para um **golem coletor**.

**Resposta:**
Para upgrades que lidam com liquidos caso o balde/tanque esteja cheia nada nunca dropa. Já em casos que lidam com itens é bom que a maioria tenha um pequeno inventário interno, porém os golems coletores ainda precisam existir
---

## Golems, cérebros e peças

### D3. ⭐ O que funciona só com o chapéu de palha + peça
Quais tarefas funcionam sem o cérebro simples, só com a peça certa?
- 💡 Sim para: colocador e quebrador simples, plantador, peneira, martelo, cata-insetos, tesoura, balde e reprodutor.
- 💡 Precisam do cérebro simples: abate com condições, colocador avançado, vários pontos.

**Resposta:**
ok, tudo que pode ter um comportamento mais avançado ou mais de um passo envolvido depende de um cérebro simples ou avançado, além de é claro na progressão da pesquisa os golems dependem de inteligencia para usar os itens para progredir ela

### D4. Plantador e enxada
O design já tinha a **enxada** (arar, plantar, colher). O **plantador** é a mesma peça com outro nome, ou são duas peças?
- 💡 A mesma peça, chamada plantador, que também ara a terra.

**Resposta:**
sim, no caso de árvores ainda precisariamos de um golem para quebrar elas (quebrar a arvore todo, evitar bloco por bloco)
### D5. Peças de reproduzir e de abater
Que nome e forma têm?
- 💡 **Cesto de ração** para reproduzir e **cutelo** para abater.

**Resposta:**
ok, não se esqueça que dependemos de uma área atribuida, um bau para pegar os itens usados para reproduzir e um bau para depositar itens (em alguns casos é importante que os golens sigam as áreas atribuidas porém não deem softlock em coisas que estão ná área mas não estão acessíveis (animal de outro curral por exemplo))
### D6. Aspirador de pó
- Ele **puxa** os itens até o golem parado no centro, ou só faz o golem pegar de mais longe?
- Fica em qual encaixe?
- 💡 Puxa os itens e fica no **coração**, para os braços ficarem livres (ex.: peneira + aspirador).

**Resposta:**
ok
### D7. O que aumenta a área de coleta
- Os níveis de cérebro?
- Uma peça própria?
- O aspirador em níveis (simples, melhorado...)?

**Resposta:**
O aspirador aumenta a área de coleta, porém o cérebro aumenta o tamanho da área que pode ser designada
### D8. Golem lutador
- Qual peça de braço ele usa (espada, punhos...)?
- Qual cérebro ele precisa? O design atual põe combate no **cérebro avançado**.
- Blobs fracos podem ser enfrentados mais cedo, com o cérebro simples?

**Resposta:**
Espadas, escudos, lanças (podendo ter lança/escudo, espada/espada, espada/escudo) crossbows e lança chamas (A estação de carregamento também vai servir de estação de reparo porém vai exigir ingredientes para o conserto)

### D9. Golem especializado da montadora
O que é o "golem mais especializado" que opera a montadora?
- 💡 Ferro + mãos hábeis.

**Resposta:**
ok
---

## Golem de lã

### D10. Altura de cruzeiro
É uma altura fixa (ex.: 3 blocos acima da interface), ou marcada pelo jogador para cada rede, com a Batuta?
- 💡 Marcada por rede: ajuda a organizar fábricas com vários andares.

**Resposta:**
ok
### D11. Era do golem de lã
O armazenamento é útil cedo, e a lã já aparece na era 2. Ele vem na era 2 ou na era 4?

**Resposta:**
O armazenamento é extremamente importante para o mod não se tornar massante, quando mais fácil o acesso, melhor

### D12. Encaixes do golem de lã
Ele tem cabeça, braços e coração como os outros? Ou é fixo, só com cérebro?

**Resposta:**
pode receber apenas upgrades para carregar mais itens por vez para depositar na interface ou maiores baterias

### D13. Como o golem de lã leva energia
É uma carga que ele pega num upgrade de energia e entrega em outro, como se fosse um item? Quanto ele leva por viagem?

**Resposta:**
uma quantidade consideravel

### D14. Golem balão e golem de lã
O golem balão do transporte distante é do mesmo "tipo" do golem de lã, ou só parecido no visual?

**Resposta:**
parecidos

### D15. O golem de lã pode ser atacado ou cair?
- 💡 Não, para ser simples.

**Resposta:**
ok

---

## Ferramentas e comportamentos

### D16. Varinha de recolher
- O golem vira um **item que guarda tudo** (peças, carga, ordens) e volta igual quando colocado?
- Ou ele se desmonta e devolve as peças?
- 💡 Vira um item que guarda tudo, inclusive as ordens.

**Resposta:**
ok

### D17. "Interagir" com blocos
É clicar com a mão (alavanca, botão, porta), ou usar um item no bloco (farinha de osso, balde)? Ou os dois?

**Resposta:**
Sim, tanto usar itens em blocos quanto interagir com alavancas. Em teoria você poderia atribuir um comportamento avançado de interagir com um balde em um bloco vazio e caso uma vaca estivesse ali, esse balde deve encher

### D18. Ferramenta de pontos de caminho
A ferramenta que marca o caminho dos golems é um **modo da Batuta** ou um item separado?
- 💡 Um modo da Batuta.

**Resposta:**
ok

---

## Caminhos

### D19. Bloco de caminho
Na regra "só anda sobre um bloco específico", esse bloco vale para **todos os golems**, ou é **escolhido para cada golem**?

**Resposta:**
para cada golém, pode ser atribuido dentro da sua interface

### D20. Caminho bloqueado
Se o caminho marcado estiver bloqueado, o golem **espera** ou **desvia**?

**Resposta:**
Desvia
---

## Filtros

### D21. O que é "quantidade X"
- (a) levar X por viagem;
- (b) manter X no destino, completando até X;
- (c) deixar X na origem, sem esvaziar.
- 💡 As três, como opções do filtro.

**Resposta:**
ok

### D22. Filtros simples e avançados
Os filtros simples (permitir ou bloquear item) vêm desde o começo, e os avançados (encantamento, durabilidade, nome) chegam por upgrade?

**Resposta:**
Isso, em geral golens iniciais podem ter filtros, porém bem simples e com quantidade limitada de itens a serem filtradas

### D23. Como editar o filtro de um ponto
- 💡 Com a Batuta: clicar no ponto abre a tela de filtro.

**Resposta:**
ok
---

## Coleta

### D24. Áreas de coleta cruzadas sem filtro
Dois coletores disputam os mesmos itens.
- 💡 Cada item fica **reservado** para o primeiro golem que for buscá-lo.

**Resposta:**
Ok, porém é importante pensar se nesse calculo não exigiria mais computação

---

## Habitat de borboletas

### D25. Flores
Qualquer flor conta, ou ter mais variedade dá bônus?
- 💡 Ideia extra: **tipos de borboleta diferentes** conforme as flores, para receitas que pedem borboletas específicas.

**Resposta:**
ok

### D26. Condição quebrada
Se alguém quebra as flores e o habitat deixa de valer, o golem **para e espera**?
- 💡 Sim, e a Batuta mostra o motivo.

**Resposta:**
ok

### D27. Bloco de açúcar
É um bloco novo. Qual é a receita?
- 💡 9 açúcares.

**Resposta:**
ok

### D28. Outros habitats
Haverá outros habitats além das borboletas (abelhas, minhocas, cogumelos...)?

**Resposta:**
sim, como a base do crafting já foi definido, podemos atribuir mais situações. O mais problematico seria atribuir animações para cada situação diferente

### D29. Craftings com borboletas
Quais craftings usam borboletas? (Pode ficar para quando fizermos as fichas.)

**Resposta:**

**Resposta final (2026-12-26):** aprovado o que já está no jogo. Ver a Rodada 3, no fim do arquivo.

---

## Processamento de bloco

### D30. Peneira e martelo
- Que blocos a peneira aceita e o que tira de cada um?
- Quanto tempo leva cada bloco?
- (Pode ficar para as fichas.)

**Resposta:**

**Resposta final (2026-12-26):** aprovado o que já está no jogo. Ver a Rodada 3, no fim do arquivo.

---

## Chunks especiais

### D31. Como saber o tipo da chunk
- 💡 Uma propriedade escondida, sorteada pela semente do mundo.
- 💡 Um **item detector** mostra o tipo.
- 💡 Frequência de partida: 1 em cada 3 a 4 chunks.

**Resposta:**
ok

### D32. Tipos de chunk rica
As chunks ricas têm tipos (ferro, cobre, ouro...)? O tipo decidiria o que a mineradora tira dali.
- 💡 Sim: dá motivo para espalhar mineradoras.

**Resposta:**
Ricas em minérios é genérico e por tier. Uma mineradora simples vai dar todos os minérios básicos, o médio todos os minérios médios e a avançada todos os minérios avançados (todos por chance, exemplo: 15% de ferro, 25% de cobre...)

### D33. A chunk se esgota?
Ela se esgota com o tempo, ou dura para sempre, como as bombas?

**Resposta:**
Dura para sempre

### D34. Limite das mineradoras
1 mineradora por chunk, ou 1 de cada nível?

**Resposta:**
4 de cada nível por chunk

### D35. Suco e minério juntos
Uma chunk pode ter suco e ser rica em minério ao mesmo tempo?

**Resposta:**
sim

---

## Suco

### D36. ⭐ O que é o suco
- É o fluido próprio do mod?
- Para que serve: energia dos golems, ingrediente da montadora, base da suqueira, combustível...?
- Qual peça opera a bomba de suco?

**Resposta:**
Ingrediente, ingrediente para combustivel
Chave inglesa

---

## Estruturas

### D37. Bombas de água e de lava
- Precisam de golem atribuído?
- Têm limite por chunk?
- Lava infinita é forte: em que era aparece?

**Resposta:**
Todas estruturas dependem de algum golem atribuido
Aguá não tem, lava tem limite de 2 por chunk e precisa ter na chunk assim como o suco

### D38. ⭐ Operador de cada estrutura
Para cada estrutura: qual material de golem e qual peça de braço.
- 💡 Isso pode ir na **ficha** de cada estrutura, quando você mandar as esquemáticas.

**Resposta:**

### D39. ⭐ Versões pequenas
O design antigo dizia que as estações teriam versão pequena (1 bloco) e grande (multibloco).
- Agora tudo é multibloco?
- Ou algumas têm versão pequena para o começo (fornalha, mesa, carregador)?

**Resposta:**
optei por apenas um tipo de estrutura com alguns upgrades, a ideia é seguir algo semelhante ao satisfactory, onde upgrades existem, porém o foco é na variedade de linhas de produção e máquinas

### D40. Mineradoras
- Que recursos saem de cada nível?
- A "picareta melhor" são picaretas em níveis (pedra, ferro, diamante)?
- O upgrade do Nether gera recursos do Nether **no lugar** dos normais, ou **junto**?

**Resposta:**
Vamos discutir depois para balancearmos os itens
Sim
Gera no lugar dos normais, Esse upgrade assim como os upgrades de nergia, liquido, combustão e manivela são estruturas adjacentes a estrutura principal

### D41. Eletrificador
- A energia que ele acumula vem de onde: do upgrade de energia, da chuva e dos raios?
- Ele também **produz** energia para a base (a que sobra)?

**Resposta:**
Sim para todas as afirmações

### D42. O que faz o gerador girar
Manivela girada por golem, roda d'água, combustão, outra coisa?

**Resposta:**
Um golem sempre vai ficar dentro da roda do gerador correndo, os upgrades apenas melhoram a produção de energia

### D43. Engrenagens "compatíveis com o Create"
- (a) As nossas engrenagens se conectam com as do Create?
- (b) Ou usamos as do próprio Create quando ele estiver instalado?
- O Create é opcional, então o mod precisa ter engrenagens próprias para funcionar sem ele.
- 💡 (a).

**Resposta:**
ok

### D44. Mobtrap
- Que mobs?
- Os mobs aparecem de verdade, ou a estrutura só sorteia os drops?
- 💡 Só sorteia os drops, como nas borboletas: muito mais leve.

**Resposta:**
ok, e apresentam uma animação simples para mostrar

### D45. Decantador
A entrada é só líquido, ou líquido + itens?

**Resposta:**
liquido + itens

---

## Portal dimensional

### D46. O que os blobs deixam ao morrer
Carne, gosma, essência...? Para que serve?
- 💡 Material das peças de combate e entrada do montador da Golem Mãe.

**Resposta:**
ok, além disso liberam itens para serem usados em linhas de produção mais específicas

### D47. O que decide o nível do blob
O que entra no portal, os upgrades do portal, ou os dois?

**Resposta:**
pode ser discutido depois

**Resposta final (2026-12-26):** aprovado o que já está no jogo. Ver a Rodada 3, no fim do arquivo.

### D48. Os blobs atacam os golems?
Se atacarem, a armadura passa a importar e surge a necessidade de **consertar golems**.

**Resposta:**
Sim

### D49. Tamanho da arena
Fixo, ou cresce com o nível do portal?

**Resposta:**
fico

### D50. Eventos de defesa
O portal substitui os "eventos de defesa" do design, ou são coisas diferentes?

**Resposta:**
substitui

### D51. Proposta anti-lag do portal
1. Limite de blobs vivos por portal.
2. Blob que não morre a tempo derrete.
3. Blobs presos à arena.
4. Só invoca com um golem lutador atribuído.

Aprova as quatro? Quer mudar alguma?

**Resposta:**
aprova os 4

---

## Transporte distante

### D52. Como ligar duas estações
- 💡 Com a Batuta: clicar numa e depois na outra.

**Resposta:**
Além da batuta também poder atribuir por endereço

### D53. Modo complexo de distribuição
- Vem de um upgrade ou já vem liberado?
- Que regras tem além de rodízio, mais próximo, mais distante e aleatório?
- 💡 Prioridade (encher um destino antes do próximo) e divisão por porcentagem.

**Resposta:**
sempre liberado
essas regras
ok

### D54. Destino longe de qualquer jogador
- 💡 A carga chega mesmo assim e fica guardada até a área carregar. Não força áreas carregadas, que pesam.

**Resposta:**
ok

### D55. Entre dimensões
Funciona entre Nether, End e o mundo normal? Talvez com um upgrade?

**Resposta:**
Sim, com upgrades

### D56. Custo e limites
- Quanto leva por viagem?
- Quanto tempo demora: fixo, ou depende da distância?
- Gasta energia ou suco?
- Tem distância máxima?

**Resposta:**
pode ser discutido depois

**Resposta final (2026-12-26):** aprovado o que já está no jogo. Ver a Rodada 3, no fim do arquivo.

### D57. O golem balão é um item?
Ele precisa ser fabricado e colocado na estação (mais balões = mais viagens ao mesmo tempo)? Ou é só enfeite?

**Resposta:**
Você precisa colocar golens balão dentro da estrutura, gostei da sugestão de mais balões porém com um certo limite

### D58. Era do transporte distante
- 💡 Fim de jogo (era 6), para não tirar a graça das linhas de golems carregadores.

**Resposta:**
Ele não precisa ser tão endgame, já que vai ser lento e transportar muitos itens, podemos balancear depois

---

## Armazenamento

### D59. O que conta como "conectado"
- Só prateleiras, ou qualquer baú e barril com conector ao lado?
- Tem alcance máximo a partir da interface?

**Resposta:**
Qualquer inventário que tenha um bloco de conector adjacente para o golem lã interagir
alcance generoso

### D60. Guardar itens
Quando o jogador coloca itens na interface, para qual prateleira os golems de lã levam?
- 💡 Para a que já tem aquele item; se nenhuma tiver, para a primeira com espaço.

**Resposta:**
ok

### D61. Crafting na interface
- 💡 Ao clicar no resultado, a interface **pede os ingredientes sozinha**, e o item sai quando os golems chegam.

**Resposta:**
ok

### D62. Capacidade das prateleiras
O tamanho da estrutura define quanto cabe? Elas têm níveis?

**Resposta:**
uma estrutura de tamanho fixo, se necessário podemos colocar várias e ligar ao sistema. Ela já vai ter um tamanho generoso e uma barra de pesquisa em cima para encontrar itens

---

## Upgrades de estrutura e energia

### D63. Funções da manivela
O que exatamente a manivela faz nas estruturas?

**Resposta:**
Aumenta a velocidade de estrutura desde que tenha um golem rodando ela

### D64. Um upgrade para duas estruturas
Um upgrade encostado em duas estruturas serve as duas?

**Resposta:**
funciona pela metade da eficiência (manivela só pode ser atribuida a uma)

### D65. Vários upgrades na mesma estrutura
Os efeitos se somam (ex.: combustão + manivela)? Pode repetir o mesmo upgrade?

**Resposta:**
apenas 1 upgrade (em casos como crafting que pode aceitar liquidos, energia e tudo mais ai são aceitos mais upgrades)

### D66. Quem abastece os upgrades
Os golems levam combustível e líquido direto até o upgrade, ou o upgrade puxa do porto da estrutura?

**Resposta:**
Golems levam até os upgrades

### D67. Manivela e corda
O design antigo tinha a "estação de mola", com corda dada pelo jogador ou por golems. A manivela é a mesma ideia?
- 💡 Juntar as duas: a corda vira a energia de manivela.

**Resposta:**
ok

### D68. ⭐ Quantas energias existem
Hoje são três:
1. a **corda** dos golems, que eles gastam e recarregam;
2. a **rotação**, que vai do gerador para as estações de carregamento;
3. a **energia** do upgrade, que vai para qualquer estrutura com upgrade de energia.

- 💡 Simplificar: a corda continua sendo a única energia dos golems, e a rotação é só a forma de levá-la até o carregador.

**Resposta:**
ok, além disso seria interação em alguns casos upgrade de coração que acrescentasse baterias, motor a combustão por itens ou liquidos, porém as estações são mais eficientes com os recursos consumidos e o player não precisa delegar um bloco de input de combustivel para os golems

---

## Animais

### D69. Comida para reproduzir
De onde vem a comida (trigo, cenoura, sementes)?
- 💡 O golem pega no ponto de entrada (azul), como no transporte.

**Resposta:**
ok

### D70. Leite
Sai em **baldes** (precisa receber baldes vazios), ou como **líquido** no tanque do golem?
- 💡 Líquido: combina com a suqueira e o decantador.

**Resposta:**
Liquido, porém caso não haja o upgrade de tanque, apenas baldes, obrigando o golem a depositar em um tanque

### D71. Cérebro para as tarefas de animais
- 💡 Leite, lã e reproduzir só com chapéu + peça. O abate com condições pede o cérebro simples.

**Resposta:**
ok

### D72. Animais permitidos no abate
- 💡 Só animais de fazenda (vaca, porco, ovelha, galinha, coelho...). A lista fica por dados, para modpacks mudarem.

**Resposta:**
ok
---

## Plantação

### D73. Duas formas de plantar árvores
As duas formas convivem?
- 💡 Sim: o plantador com blocos espaçados é o modo simples; o colocador avançado é o modo complexo.

**Resposta:**
ok

### D74. Quem corta as árvores
O machado corta e o plantador replanta? Ou o machado também replanta?

**Resposta:**
o machado não replanta

### D75. Farinha de osso
O plantador usa farinha de osso se tiver no inventário, ou isso fica só com o **regador**?

**Resposta:**
só com o regador, ele também vai poder aceitar o upgrade de tanque e caso tenha suco vai aumentar o crescimento mais rápido e eficiente

---

## Golem Mãe

### D76. "Constante"
- O montador enche uma **barra de progresso** enquanto é alimentado?
- Se a alimentação para, a barra para ou cai?

**Resposta:**
A barra não cai, o interessante seria ter uma barra de progresso por estágios, porém também monstrar a construção gradual dentro da estrutura

### D77. Entradas do montador
Quais linhas de produção são obrigatórias? Sugestão no `PLANO.md`, seção 10:
- suco;
- minérios avançados e do Nether;
- restos de blobs;
- itens eletrificados;
- líquidos da suqueira;
- borboletas;
- cérebros avançados;
- recursos do mar.

**Resposta:**
ok

### D78. A luta
- Onde acontece: numa arena limpa, como a do portal?
- A Mãe ataca a base, ou só os golems?
- Se os golems perderem: ela some, fica esperando, ou destrói o montador?

**Resposta:**
Ataca todas as entidades, caso a gente perca ela volta para a estação e você perde parte do progresso

### D79. Recompensa
- O que a Mãe deixa ao morrer?
- Algo que libera um golem ou peça final? Um troféu?
- Dá para criar outra Mãe depois?

**Resposta:**
Ela dropa amor pelos filhos
A mãe é unica

### D80. Limite de lutadores
É uma luta com muitos golems ao mesmo tempo. Precisamos de um limite de lutadores na arena por causa do desempenho?

**Resposta:**
é interessante, poder atribuir apenas um número x de golems, focando na estratégia e na composição desse pequeno exército

### D81. O jogador na luta
Ele só assiste, comanda pela Batuta, ou dá suporte (curar, consertar)?

**Resposta:**
Pode consertar ou entrar na visão de um de seus golens para atacar junto

---

## Progressão e pesquisa

### D82. ⭐ Formato da pesquisa
- 💡 Cada tecnologia é um **projeto** que pede **amostras** de itens e líquidos, entregues aos poucos pelos golems.
- Outras opções: pontos de pesquisa genéricos, um minigame, itens "anotações".

**Resposta:**
ok

### D83. Árvore ou livre
A pesquisa é em árvore (uma tecnologia pede outra antes), ou livre dentro de cada era?

**Resposta:**
uma árvore

### D84. Tela ou livro de pesquisa
Uma tela ou livro mostrando a árvore de pesquisa, para guiar o jogador?

**Resposta:**
Livro

### D85. Primeira bancada de pesquisa
Quem opera bancadas é o golem de argila, que só chega na era 3. Mas a primeira pesquisa está na era 2.
- 💡 Uma bancada simples que o **jogador** opera à mão na era 2. A bancada operada por argila vem na era 3.

**Resposta:**
Boa sugestão, Além disso a pesquisa não necessáriamente precisa ser feita só pelo golem de argila, pode também ser feita pelo de madeira, cobre ou ferro (pesquisa de plantações exige golém de madeira, pesquisa de combate exige golém de ferro, de liquido exige golem de cobre)
um minigame para o earlygame quando os player fazem a pesquisa é interessante, além de exigir os itens

### D86. Era do suco
A bomba de suco ficou na era 4. Se o suco for combustível ou ingrediente básico, precisa vir antes?

**Resposta:**
Podemos discutir depois

### D87. ⭐ Ordem das eras
O esboço de eras do `PLANO.md`, seção 11.2, faz sentido? O que você mudaria?

**Resposta:**
Vamos discutindo aos poucos

---

# Rodada 2

### D88. ⭐ Combate e o "par igual" nos braços

**Resposta:** siga com a sugestão (mão principal + mão secundária só no combate)

### D89. ⭐ Entrar na visão de um golem

**Resposta:** O jogador senta numa cadeira e pode controlar o golem no combate

### D95. ⭐ Programação avançada

**Resposta:** ótima sugestão (lista de passos = simples; runas = complexo; armário de peças; cérebro avançado)

### D98. ⭐ Estoques

**Resposta:** multiblocos, estoques para produção e prateleiras para players

### D100. ⭐ Gerador: o golem da roda gasta energia?

**Resposta:** gasta menos energia que outros, mas ainda precisa recarregar

### D110. Quando o corredor do gerador vai recarregar

**Resposta:** Pequeno estoque de rotação

### D114. Cadeira de controle
*(antes numerada D111 por engano; o D111 é o transporte pesado)*


**Resposta:** vale para qualquer situação que você quer controlar seu golem, limite razoável, era avançada

### D101. Conserto na estação de carregamento

**Resposta:** ok (ingredientes dependem do material do golem e podem ser entregues pelos portos; o golem vai sozinho se consertar quando está ferido)

### D108. Material do golem do gerador

**Resposta:** qualquer golem terrestre; golems mais leves/rápidos (como palha) geram um pouco mais de rotação

### D113. Quando a corda acaba
*(antes numerada D110 por engano; o D110 é a recarga do corredor do gerador)*


**Resposta:** desliga parado onde estiver até o jogador (mão vazia ou Batuta) ou um golem carregador dar corda; não morre nem perde a carga

### D97. Crafting livre

**Resposta:** ok (~25% mais lento que a receita designada e escolhe a primeira receita completa que os itens formam)

### D103. Tamanho dos upgrades de estrutura

**Resposta:** ok (bloco único encostado no Porto de Upgrade para Combustão, Energia e Líquidos; pequeno multibloco 2×2 para Manivela e Nether)

---

# Rodada 3 (2026-12-26): aprovação do que já estava no jogo

Estas dúvidas foram implementadas pelas sugestões do agente antes de você responder. Na revisão de 26/12 você aprovou todas como estão.

### D29. Craftings com borboletas

**Resposta:** aprovado. 4 borboletas (Dourada, Celeste, Rubi, Esmeralda, conforme a cor das flores) e 7 receitas: Pedra Luminosa, Balde de Suco, Lápis-lazúli, Redstone, Pó de Blaze, Farinha de Osso e Esmeralda.

### D30. Peneira e martelo

**Resposta:** aprovado. A Peneira aceita Cascalho, Areia, Terra, Areia das Almas e Argila e tira recursos sorteados. O Martelo tritura no lugar (Pedra → Pedregulho → Cascalho → Areia → Argila, e outras cadeias) e para no estágio do filtro. Chances e tempos finos ficam para o balanceamento.

### D47. O que decide o nível do blob

**Resposta:** aprovado. O jogador escolhe o nível na tela do portal. O catalisador é o mesmo; o nível 2 pede também 250 mB de Suco ou 1.000 RF, e o nível 3 pede 500 mB de Suco + 2.000 RF (pelos upgrades).

### D56. Transporte distante: custo e limites

**Resposta:** aprovado. Cada balão (Golem de Lã) leva 16 itens, de 1 a 4 balões (até 64 por viagem); ~5 s por viagem, mais rápido com mais balões e upgrades; sem distância máxima nem custo na mesma dimensão; 500 RF por viagem entre dimensões; era 5.

### D90. "Amor pelos filhos"

**Resposta:** aprovado. O troféu não é gasto: clique direito num golem dá ★ Supervigoroso (+50% corda, +40% vida, +15% velocidade), cura e corda cheia.

### D92. Chunk com lava

**Resposta:** aprovado. Mesma frequência das outras chunks especiais (~1 em 4, pela semente do mundo), com até 2 Bombas de Lava por chunk.

### D94. Copiar e colar configurações

**Resposta:** aprovado (c). O modo Copiar da Batuta copia e cola na hora; o Cartão de Configuração guarda em baús. Ao colar num golem com cérebro menor, aplica o que cabe e avisa o que ajustou.

### D96. Interface de entrega

**Resposta:** aprovado. Bloco remoto ligado à Interface principal (até 32 blocos), com 9 espaços de Entrada, 6 pedidos contínuos (manter 16/32/64) e 9 de Saída. Jogadores e golems comuns põem e tiram itens.

### D105. Alvos inalcançáveis

**Resposta:** aprovado. Sem caminho até um alvo (ponto, item no chão, animal, colega a recarregar, bloco), o golem o pula por 30 segundos e passa ao próximo.

### D106. Machado derrubando a árvore inteira

**Resposta:** aprovado. Derruba troncos e folhas de uma vez; tudo (troncos, mudas, gravetos, maçãs) vai para o inventário de árvores (64 itens), nada fica no chão, e ele não replanta. (Diferente da sugestão antiga, em que as folhas sumiam aos poucos.)

### D109. Ligar estações por endereço

**Resposta:** aprovado (a). O jogador dá um nome à estação na tela; o destino é digitado ou escolhido entre os nomes registrados. Ligar pela Batuta (D52) continua como plano futuro.

### D111. Transporte pesado

**Resposta:** aprovado. O Barril de Carga no coração dá +32 itens por viagem a qualquer golem com encaixe de coração, sem material específico.

---

# Rodada 4 (2026-12-27): revisão de mecânicas

### D115. Peça de trabalho que o golem não usa
Dava para encaixar uma peça num golem que não sabe usá-la (ex.: o Machado num golem de pedra), e ele ficava parado sem aviso.

**Resposta:** recusar a peça (a sugestão). A peça não encaixa; a mensagem diz que aquele golem não sabe usá-la, e a dica da peça mostra para quais golems ela serve.

### D116. Produto que o filtro de entrega recusa
O produto recusado pelo filtro sumia (peneira, pesca, tosquia) ou ficava no chão (abate).

**Resposta:** não fazer o trabalho (a sugestão). O golem não peneira, não pesca, não tosquia e não abate se o filtro de entrega recusa tudo o que aquilo daria. Quando vem misturado (peneira, pesca, abate), o que o filtro não pediu vai junto para o baú de entrega. Nada some e nada cai no chão.

---

# Rodada 5 (2026-12-31): progressão e combustível

### D91. A Mãe é única
É uma por mundo ou uma por jogador?

**Resposta:** uma por jogador (a sugestão). Cada jogador só tem uma Golem Mãe acordada por vez; depois de vencê-la (ou se ela sumir), pode acordar outra.

### D93. Combustível de suco
Que combustível o suco vira, e onde?

**Resposta:** Óleo de Semente no Decantador (a sugestão). 250 mB de suco + 8 sementes dão 1 Óleo de Semente, que queima o dobro do carvão no Motor a Combustão, no Upgrade de Combustão e nas fornalhas.

### D99. Inventário interno das peças
Quanto cabe no inventário interno das peças que mexem com itens?

**Resposta:** 1 pilha, e o Barril aumenta (a sugestão). As peças de trabalho que colhem, cavam ou pegam itens no mundo dão +64 de espaço; o Barril de Carga no coração continua dando +32.

### D107. Em que era entra o armazenamento
**Resposta:** era 2 (a sugestão), logo depois da palha. Já era assim nos objetivos do Livro (Prateleira e golem de lã na segunda era).

### D102. Minigame da pesquisa
**Resposta:** só no 1º projeto de cada ramo (a sugestão). O primeiro projeto de cada ramo pede um minigame curto na Bancada; depois os golems pesquisam sozinhos aquele ramo.
**Atualização (31/12/2026):** a barra da pesquisa passou a andar só com golem. O minigame virou o **destrave**: ligar o circuito libera o 1º projeto do ramo para começar, e o golem pesquisa até o fim, como nos outros.

### D104. Animações dos habitats e da Armadilha
**Resposta:** conjunto genérico por dados (a sugestão). Cinco animações prontas (nenhuma, bater, mexer as mãos, girar, andar e pular); cada estrutura escolhe uma no arquivo da forma (`operator_animation`).

### D112. Energia de outros mods
**Resposta:** só RF/FE, na era 4 (a sugestão). O Carregador aceita RF/FE de cabos de outros mods pelos Portos de Rotação, depois da pesquisa Automação Industrial. Ars Nouveau e outros ficam de fora.

### D38. Operador de cada estrutura
**Resposta (31/12/2026):** peça por família (a sugestão). Mineradoras pedem a Picareta do nível certo; Bombas, Suqueira, Decantador e Eletrificador pedem Chave Inglesa; Processador de Madeira pede Machado; Fornão pede Luvas de Forno; Cultivador de Cérebros pede Mãos Hábeis; Mesa Avançada (Luvas de Couro) e Montadora (Mãos Hábeis) continuam. Fica no campo `operator_part` de cada forma.
- O Eletrificador ficou com a Chave Inglesa (e não Mãos Hábeis) porque o golem de cobre, que tem bônus nele, não usa Mãos Hábeis.

### D40. Mineradoras: balanceamento
**Resposta (31/12/2026):** diamante mais raro (a sugestão). Avançada: diamante 8%, esmeralda 6%, ouro 26%, ferro 26%, redstone 22%, obsidiana 12%. Nether: detrito antigo 3%, quartzo 32%, pepita 24%, glowstone 19%, magma 12%, netherrack 10%. Básica e Média sem mudança. Ajustável pela aba Mineradoras do `/golemmancy dev`.

### D86. Era do suco
**Resposta (31/12/2026):** era 3, com o cobre (a sugestão). O Suco só sai da Bomba de Suco, liberada pela pesquisa Dinâmica de Fluidos.

