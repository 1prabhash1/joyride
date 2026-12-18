# Verificar o Joyride Workspace

## Conferir o APK publicado

Baixe o APK e o arquivo `.sha256` da [Release v0.1.24-workspace.1](https://github.com/wtfjax/joyride/releases/tag/v0.1.24-workspace.1). Os comandos abaixo usam Linux e Android SDK Build Tools 37.0.0.

```sh
apk=Joyride-Workspace-0.1.24.apk
tools="$ANDROID_HOME/build-tools/37.0.0"
sha256sum -c "$apk.sha256"
"$tools/apksigner" verify --verbose --print-certs "$apk"
"$tools/zipalign" -c -P 16 4 "$apk"
"$tools/aapt2" dump badging "$apk"
```

| Campo | Valor esperado |
| --- | --- |
| SHA-256 do APK | `01656ecc1929696ddd53040e152ecf2e893ac1c4c44cbe1c5d7b9bba54f4734a` |
| SHA-256 do certificado | `1540427fb4edc16c5bb3d014c580b4c2ede9a23fea0fdc9d0735f3dd1cdc1231` |
| Pacote | `inc.fun.joyride.workspace` |
| Nome e versão | Joyride Workspace · 0.1.24-workspace (25) |
| Plataforma | Android 13+ (API 33), ARM64 (`arm64-v8a`) |

O certificado é próprio deste fork. Um hash confere a integridade em relação à referência. Uma assinatura válida identifica a chave usada. Nenhuma dessas verificações, sozinha, garante que o aplicativo seja seguro. Se a origem ou a assinatura for inesperada, interrompa a instalação.

## Compilar e comparar com o código público

Use JDK 21, Android SDK Platform 37.0, Build Tools 36.0.0 e 37.0.0, Node.js 24 e Python 3. Configure `JAVA_HOME` e `ANDROID_HOME`. O wrapper fixa Gradle 9.6.1. O build da variante `workspace` usa o mesmo código da variante de produção e um identificador independente.

```sh
git clone --branch v0.1.24-workspace.1 https://github.com/wtfjax/joyride.git
cd joyride
git diff --exit-code 66e9cad1699ad28df3994e2af73a35b7b84bd370 HEAD -- app kernel gradle gradlew build.gradle.kts settings.gradle.kts gradle.properties
unset SKYDROID_STORE SKYDROID_PASSWORD
./gradlew assembleWorkspace testDebugUnitTest assembleDebugAndroidTest lintWorkspace
node --test --test-isolation=none tests/*.test.mjs
python3 scripts/compare_apk.py ../Joyride-Workspace-0.1.24.apk app/build/outputs/apk/workspace/app-workspace-unsigned.apk
```

O último comando pressupõe que o APK baixado esteja no diretório acima do clone. O script confere o SHA-256 publicado, rejeita nomes duplicados e compara o conteúdo descompactado de cada entrada. Exclui os três arquivos de assinatura do APK publicado e o identificador de revisão do Gradle. A comparação por entrada não verifica ordem, compressão nem blocos externos às entradas ZIP. Verifique também a assinatura com `apksigner`.

**Por que a revisão interna é diferente?** A primeira compilação foi feita com alterações locais antes de registrá-las no Git. Por isso `META-INF/version-control-info.textproto` aponta para a base `866734f`. O código com as alterações está no [commit 66e9cad](https://github.com/wtfjax/joyride/commit/66e9cad1699ad28df3994e2af73a35b7b84bd370). Uma nova compilação pode gravar outro commit ou indicar ausência de metadados Git. A tag inclui também a documentação e o script de comparação.

Para instalar sua própria compilação, assine o APK com uma chave sua. Android exige a mesma chave para atualizações. Para desenvolvimento, `./gradlew assembleDebug` cria um pacote separado em `app/build/outputs/apk/debug/app-debug.apk`. O script `scripts/release.sh` é do projeto original e gera outra variante.

## O que foi testado

Em uma cópia limpa do commit funcional, com Temurin 21.0.13.1, Gradle 9.6.1 e Node 24.22.3, todos os **39 testes JVM e 118 testes JavaScript** passaram. O Android Lint terminou com zero erros e 21 avisos no modo offline. A execução com rede também apontou cinco avisos de versões de dependências. Os demais avisos incluem compatibilidade de arquitetura, referências estáticas a contexto Android e sugestões de estilo.

O APK assinado e a compilação limpa apresentaram **65 entradas com conteúdo idêntico**, incluindo DEX, bibliotecas nativas, manifesto e recursos. As diferenças observadas ficaram nos três arquivos de assinatura e nos metadados Git.

O pacote de testes instrumentados foi compilado. Os testes de interface e a conexão real com o Skydive ainda não foram executados. Em um aparelho de teste compatível, configure `ANDROID_SERIAL` e rode `./gradlew connectedDebugAndroidTest`. O [benchmark local](benchmark.md) não requer conta do ChatGPT.
