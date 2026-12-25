# Vivamax IA

App Android (Kotlin + Jetpack Compose) para transformar desenho em **versão foto real humana**, gerando imagens grátis pela API pública do [Pollinations.ai](https://pollinations.ai).

## O que o app faz

- Escolher um desenho da galeria como referência visual.
- Presets tocáveis de transformação: **Foto real humana**, **Coreana 37-39**, **Praia corpo todo**, **Em casa pose de lado**, **Selfie 360p** e **Sorrindo**.
- Campo "descreva o desenho" (roupa, cabelo, pose) e prompt livre para aumentar a fidelidade.
- Botão **Gerar imagem**: monta o prompt final em inglês a partir dos presets + descrição e baixa o JPEG gerado (768×1024).
- **Salvar na galeria** (álbum `Pictures/Vivamax IA`) e **Compartilhar**.
- **Histórico** das imagens geradas, salvo no próprio aparelho.

## Limites do plano grátis (honesto)

- A geração usa a API clássica gratuita do Pollinations: **sem cadastro e sem chave**, mas com limite de **1 imagem por vez, a cada ~45 segundos** por IP. O app mostra um contador regressivo depois de cada geração (e quando a API responde 402/429).
- É **texto→imagem**: o desenho escolhido serve de referência para você descrever, mas **não é enviado** para a API. Por isso a fidelidade ao desenho original é limitada — quanto melhor a descrição (roupa, cabelo, pose, cenário), mais perto do original o resultado chega.
- As imagens podem trazer uma pequena marca do Pollinations e a disponibilidade do serviço gratuito pode mudar.

## Como gerar o APK (GitHub Actions)

1. Suba esta pasta para um repositório no GitHub (branch `main`).
2. O workflow `.github/workflows/build-apk.yml` roda sozinho a cada push em `android/**` — ou manualmente em **Actions → Build APK (Vivamax IA) → Run workflow**.
3. Ao terminar, o APK fica disponível:
   - como **artifact** `vivamax-ia-apk` na página da execução; e
   - numa **Release** `apk-<número>` com o arquivo `app-debug.apk` para baixar e instalar no celular (permita "instalar apps desconhecidos" se o Android pedir).

## Estrutura

```
vivamax-ia/
├── android/                  # projeto Android (minSdk 26)
│   └── app/src/main/java/com/carlos/vivamaxia/MainActivity.kt
└── .github/workflows/build-apk.yml
```

Requisitos para compilar localmente (opcional): Android Studio ou JDK 17 + Android SDK 34. O wrapper do Gradle é gerado pelo workflow se não existir.
