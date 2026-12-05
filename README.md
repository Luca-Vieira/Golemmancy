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
