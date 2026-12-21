# FFlag Injector — Root edition

A versão root do FFlag Injector para Android. Ela é o fork da edição Shizuku e mantém a mesma interface, editor JSON, presets, importação de arquivos, backup, restauração e aplicação de flags.

## Requisitos

- Android 8.0+.
- Root funcional e `/system/bin/su`.
- Roblox instalado.

## Instalação

Baixe `FFlagInjector-Root.apk` no release mais recente e instale. Conceda acesso root quando solicitado pelo sistema.

## Build

O projeto usa `aapt2`, `javac`, `d8` e `apksigner`, sem Gradle:

```bash
bash build.sh
```

O APK é gerado em `build/FFlagInjector.apk`.

## Diferença entre as edições

- **Shizuku:** executa comandos pelo Shizuku/Shizuku Next, sem o app chamar `su`.
- **Root:** executa comandos diretamente por `/system/bin/su`.

Roblox pode ignorar silenciosamente FastFlags que não estejam na allowlist atual de configuração local.
