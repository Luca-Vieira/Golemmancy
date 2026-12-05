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
