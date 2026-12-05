# Golemmancy

Mod de golems modulares para **Minecraft 1.21.1** com **NeoForge**.

O design do mod está em [docs/DESIGN.md](docs/DESIGN.md).

## Como testar no jogo

**Pelo IntelliJ IDEA:** abra esta pasta, espere o Gradle terminar de sincronizar e rode a configuração **Client**.

**Pelo terminal:**

```powershell
.\gradlew.bat runClient
```

## Como gerar o arquivo do mod

```powershell
.\gradlew.bat build
```

O `.jar` sai em `build/libs/`.

---

Projeto criado a partir do [modelo oficial do NeoForge](https://github.com/NeoForgeMDKs/MDK-1.21.1-ModDevGradle) (licença do modelo em `TEMPLATE_LICENSE.txt`).

## Testes automáticos e desempenho

```powershell
.\gradlew.bat runGameTestServer
```

Roda os testes do jogo: transporte entre baús e o teste de carga com 150 golems. No log, procure as linhas `[desempenho]`.

Para gravar um perfil e descobrir onde o tempo vai (arquivo `run/profile.jfr`):

```powershell
.\gradlew.bat runGameTestServer -Pprofile
```

## Mods de ajuda no jogo de teste

O `runClient` abre o jogo com alguns mods de ajuda, baixados do Modrinth para `run/mods` (versões em `gradle.properties`):

| Mod | Para quê |
|---|---|
| JEI | Ver itens e receitas |
| KubeJS (+ Rhino, Better Advanced Tooltips) | Scripts; base para a compatibilidade futura |
| Create | **Esquemáticas**: desenhar multiblocos no jogo e salvar para o Golemmancy usar |

Os testes automáticos (`runGameTestServer`) rodam em `run-gametest`, **só com o Golemmancy**, para as medições de desempenho não mudarem.

Outros `.jar` colocados à mão em `run/mods` são mantidos; os mods de ajuda têm o prefixo `dev-`.

### Mandar um multibloco
1. No jogo, pegue a **Pena e Esquemática** (Schematic and Quill) do Create.
2. Clique direito nos dois cantos opostos da estrutura e confirme; dê um nome (ex.: `forno_grande`).
3. O arquivo vai para `run/schematics/forno_grande.nbt`. É só dizer o nome: o Claude lê o arquivo de lá.
