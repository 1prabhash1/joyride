# Joyride Workspace

**Cliente experimental e independente do Skydive para Android 13+ em celulares ARM64.** Este fork deriva do [Joyride de fundotinc](https://github.com/fundotinc/joyride) e pode ser instalado ao lado dele. O projeto não tem afiliação com a OpenAI. O suporte oficial ao Skydive é para desktop.

[Baixar o APK e o SHA-256](https://github.com/wtfjax/joyride/releases/tag/v0.1.24-workspace.1) · [Como verificar e compilar](docs/VERIFICACAO.md) · [Privacidade e segurança](SECURITY.md) · [English](docs/ENGLISH.md)

> **Antes de instalar** — Durante a sessão, o aplicativo pode compartilhar tela e microfone com a OpenAI e usar a acessibilidade para ler e controlar outros aplicativos. Evite senhas, dados bancários e informações confidenciais. No trabalho, confirme que sua organização permite esse uso.

## O que mudou

O aplicativo original enviava o token de acesso e exibia uma mensagem sobre o plano Pro quando o serviço recusava a sessão. Não havia uma lista local de planos permitidos. A mudança busca ajudar quem usa o mesmo e-mail em mais de um espaço de trabalho.

- Ao iniciar uma sessão, o cliente envia o identificador do espaço selecionado no login quando a OpenAI o fornece. O identificador fica no mesmo registro criptografado dos tokens.
- O menu **••• → Switch account or workspace** abre uma nova autenticação no navegador. A escolha disponível depende da tela de login da OpenAI.
- Se o serviço recusar a sessão, **Back to home** permite tentar de novo com a conta atual. Também é possível trocar de conta.
- O pacote separado `inc.fun.joyride.workspace` tem nome, permissões e assinatura próprios. A instalação original continua independente.

[Comparar todas as mudanças com o Joyride 0.1.24](https://github.com/wtfjax/joyride/compare/866734f6b32d6aefb258a7bd912795cda7bc5e1e...main) · [Histórico técnico](CHANGELOG.md)

## Quem pode usar

A OpenAI decide se aceita cada sessão. Consulte a [elegibilidade de Pro e Business Premium](https://help.openai.com/en/articles/20001745) e as condições da [oferta temporária para Plus e Business Standard](https://help.openai.com/en/articles/20001753). A oferta tem liberação gradual, limite de até uma hora por semana e término anunciado para 2 de janeiro de 2027 às 10h do Pacífico. A disponibilidade pode mudar por região, conta e data.

**Não há garantia de que o serviço aceite o Android.** Os testes automatizados usam credenciais simuladas. Não houve teste com conta real nem execução dos testes de interface em celular nesta versão.

## Instalação e uso

1. Baixe o APK da [Release do fork](https://github.com/wtfjax/joyride/releases/tag/v0.1.24-workspace.1). [Confira o arquivo e a assinatura](docs/VERIFICACAO.md) ou compile a sua cópia.
2. Abra **Joyride Workspace**. Faça login pelo navegador e selecione a conta pessoal ou o espaço Business com acesso ao Skydive, se houver essa opção.
3. Em **Enable app access**, confira se o serviço é **Joyride Workspace Controls** antes de ativá-lo na Acessibilidade do Android. Só prossiga se confiar no aplicativo.
4. Toque em **Start** e revise os pedidos de microfone e compartilhamento de tela. Acompanhe as ações. Para encerrar, volte ao aplicativo e toque em **Stop**. O limite do cliente é de dez minutos por sessão.
5. Para retirar o acesso, desative **Joyride Workspace Controls** nas configurações do Android. Use **••• → Sign out** para apagar a sessão local.

O menu também oferece **Add to Quick Settings** e **Add Widget to Home**. O atalho dos ajustes rápidos permite parar uma sessão ativa.

## Créditos e licença

Código original de Thomas Dimson, [fun.inc](https://fun.inc/) e colaboradores. Fork mantido em [wtfjax/joyride](https://github.com/wtfjax/joyride), com modificações preparadas com assistência do Codex. [Licença MIT](LICENSE). Consulte também os [avisos dos componentes incluídos](app/src/main/assets/licenses/) e os cabeçalhos dos arquivos.
