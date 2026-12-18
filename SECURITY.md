# Privacidade e segurança

Este projeto é experimental. Código aberto facilita revisão independente. Os testes descritos aqui não constituem uma auditoria de segurança.

## O que o aplicativo pode fazer

- **Acessibilidade** — [Joyride Workspace Controls](app/src/main/res/xml/accessibility.xml) pode consultar a janela ativa, observar mudanças, tocar, arrastar e digitar em outros aplicativos. A permissão do Android continua habilitada após o fim da sessão até você desativá-la.
- **Tela e microfone** — O [cliente WebRTC](kernel/service/src/inc/fun/joyride/skydive/SkydivePeer.kt) transmite a tela e, em sessões de voz, o som do microfone ao serviço da OpenAI. Notificações e dados visíveis podem entrar na captura. O áudio pode incluir pessoas próximas. Não abra dados sensíveis durante uma sessão.
- **Controle** — O serviço remoto pode enviar ações para o telefone. Acompanhe cada ação, especialmente antes de enviar mensagens ou fazer compras. Toque em **Stop** se algo parecer errado. Para revogar o acesso, desative o serviço em Acessibilidade e remova a permissão do microfone no Android.

## Login, rede e armazenamento

| Destino ou recurso | Finalidade |
| --- | --- |
| `auth.openai.com/oauth/authorize` | Login no navegador por OAuth com PKCE. Na troca de conta, a URL pode conter o ID do espaço atual. Trate a URL como privada. |
| `127.0.0.1:1455/auth/callback` | Retorno local e temporário do navegador. O aplicativo verifica o parâmetro de estado antes da troca do código. |
| `auth.openai.com/oauth/token` | Troca do código e renovação de tokens por HTTPS. |
| `chatgpt.com/realtime/sd` | Solicitação HTTPS de uma sessão com o token bearer, o identificador da conta quando disponível e a oferta WebRTC. O canal de mídia usa os endereços negociados pelo WebRTC. |
| Android Keystore e preferências privadas | O registro local inclui token de acesso, token de renovação, validade e o ID de conta quando disponível. O registro usa AES-GCM com a chave do Android Keystore. [Regras de backup](app/src/main/res/xml/backup.xml). |
| Links externos | As opções de ajuda, créditos e comunidade podem abrir sites externos no navegador. |

O novo código lê dados do token para identificar o espaço de trabalho. Não valida a assinatura do token localmente para conceder acesso. A autorização cabe à OpenAI. Nenhuma nova permissão do Android, dependência de execução, telemetria ou servidor intermediário foi adicionado pelo fork. O cliente original já registra diagnósticos no Android, como duração, contagens de quadros e tipos de falha.

O protocolo experimental herdado [declara a plataforma da sessão como `macos`](kernel/service/src/inc/fun/joyride/skydive/SkydiveSignaling.java) e identifica o cliente HTTP como `Joyride-Android/1`. O serviço pode recusar a sessão ou mudar sem aviso. Avalie os termos do serviço e as regras da sua organização antes do uso.

**Sign out** apaga o registro local e a chave. Para revisar acessos e sessões remotas, consulte também as configurações de segurança da conta ChatGPT.

## Como comunicar problemas

Para problemas gerais, informe versão do aplicativo e do Android, modelo do aparelho, tipo de conta e a mensagem de erro sem dados pessoais. Em casos de segurança, use um canal privado com o mantenedor, como **Security → Report a vulnerability** se disponível. Nunca publique senhas, tokens, códigos de autenticação, URLs de retorno, IDs de conta, telas privadas ou logs sem revisão.

Para verificar a origem do binário, leia o [guia de verificação](docs/VERIFICACAO.md). A chave privada de assinatura fica fora do repositório.
