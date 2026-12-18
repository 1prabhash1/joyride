# Histórico do fork

## 0.1.24-workspace · v0.1.24-workspace.1

Base [fundotinc/joyride 866734f](https://github.com/fundotinc/joyride/commit/866734f6b32d6aefb258a7bd912795cda7bc5e1e). [Commit das alterações funcionais](https://github.com/wtfjax/joyride/commit/66e9cad1699ad28df3994e2af73a35b7b84bd370).

| Componente | Mudança |
| --- | --- |
| [ChatCredentials.kt](app/src/main/java/inc/fun/joyride/ChatCredentials.kt) | Lê `chatgpt_account_id` em `https://api.openai.com/auth` no token de acesso ou, na ausência dele, no token de identidade. Aceita letras ASCII, dígitos, hífen e sublinhado, até 128 caracteres. O plano não participa da decisão. |
| [ChatLogin.kt](app/src/main/java/inc/fun/joyride/ChatLogin.kt) | Persiste o ID com os tokens criptografados. Na renovação, conserva o ID anterior quando a resposta não informa outro. Um login novo não herda esse ID. Ao trocar, pede `prompt=select_account` e inclui `current_workspace_id` quando disponível. |
| [SkydiveSignaling.java](kernel/service/src/inc/fun/joyride/skydive/SkydiveSignaling.java) | Adiciona `ChatGPT-Account-Id` à autorização da sessão quando disponível. Sem um ID válido, conserva a solicitação apenas com o bearer. A atualização após HTTP 401 recebe as novas credenciais juntas. |
| [MainActivity.kt](app/src/main/java/inc/fun/joyride/MainActivity.kt) e [SetupViews.kt](app/src/main/java/inc/fun/joyride/art/SetupViews.kt) | Adicionam a troca de conta no menu e o retorno à tela inicial após uma recusa. A mensagem aponta para os critérios oficiais. A troca só substitui a sessão local depois do login bem-sucedido. |
| [Gradle](app/build.gradle.kts) e [recursos da variante](app/src/workspace/res/values/strings.xml) | Criam a variante independente `workspace` com base em `release`. Mantêm a versão base 0.1.24, código 25, ARM64, API mínima 33. |
| [Testes de credenciais](app/src/test/java/inc/fun/joyride/ChatCredentialsTest.kt) | Cobrem os planos simulados, sessões antigas, renovação, conta nova, prioridade das informações recebidas, ausência de ID e caracteres inválidos em cabeçalhos. |
| [Testes Android](app/src/androidTest/java/inc/fun/joyride/) | Conferem pedidos de seleção no navegador, menu, link de elegibilidade, rotação da tela e recuperação após recusa. Foram compilados, sem execução em dispositivo. |

O fork mantém o protocolo experimental de sessão, a captura de tela, o áudio, a automação por acessibilidade e o tempo máximo de sessão do projeto original. O aplicativo não altera o plano, créditos ou limites da conta. O efeito do cabeçalho de conta no serviço Skydive ainda precisa ser validado com contas reais.

Consulte o [guia de verificação](docs/VERIFICACAO.md) para refazer os testes e comparar o APK distribuído.
