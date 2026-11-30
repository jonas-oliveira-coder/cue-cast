# CueCast 🎙️📡

**CueCast** é um aplicativo Android projetado para músicos, cantores e equipes de palco realizarem ensaios e apresentações com entradas e sincronismo perfeitos.

---

## 💡 A Proposta

1. **Monitor In-Ear / Celular do Cantor:**
   - Reproduz o áudio da versão original (com voz guia ou clique/metrônomo) no fone de ouvido conectado ao celular.
   - Mostra a letra sincronizada na tela do celular com marcadores visuais de contagem regressiva para as entradas.
2. **Telão / Projeção / Transmissão Wi-Fi Local:**
   - O celular hospeda um servidor HTTP/WebSocket local (ex: `http://192.168.x.y:8080`).
   - Qualquer TV, notebook, tablet ou navegador conectado ao mesmo Wi-Fi acessa a página web que exibe o vídeo/clipe e a trilha de playback (sem a voz guia) em sincronia milimétrica.
3. **Compartilhamento Multi-dispositivo (Streamer):**
   - Outros músicos na mesma rede podem conectar seus fones ou telas ao link local para acompanhar a letra ou o áudio guia.

---

## 🛠️ Arquitetura & Stack Técnica

- **Android SDK & Kotlin:** Baseado nos padrões limpos e eficientes do projeto `ride-nav-link`.
- **M3 Design System:** Design declarativo com Material Design 3 e suporte a Dark Mode dinâmico.
- **Media Engine (ExoPlayer / Media3):** Para controle sincronizado de trilhas e tempo exato de reprodução.
- **Embedded Web Server (NanoHTTPD):** Servidor leve que gera o link Wi-Fi e sincroniza estado via WebSockets sem depender de internet externa.

---

## 📂 Estrutura de Pastas

```
cue-cast/
├── app/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/custom/cuecast/
│       │   │   ├── CueCastApp.kt
│       │   │   ├── MainActivity.kt
│       │   │   └── M3DesignSystem.kt
│       │   └── res/
│       │       ├── assets/web/index.html   # Página servida na rede Wi-Fi
│       │       └── values/strings.xml
├── build.gradle.kts
├── settings.gradle.kts
└── docs/
    └── ARCHITECTURE.md
```
