# Cadê Meu Anel?

Calendário e lembretes para quem usa anel contraceptivo. O app funciona sem internet no Android, em português do Brasil. Não exige conta e não exibe anúncios.

**Versão 1.3** · [Baixar APK assinado](https://github.com/gpr-tec/cade-meu-anel/releases/download/v1.3/CadeMeuAnel.apk) · [Ver versões](https://github.com/gpr-tec/cade-meu-anel/releases)

Para testar o fluxo antes de instalar, baixe a [demonstração](prototype.html) e abra o arquivo no navegador. Ela usa datas fictícias, sem salvar dados nem enviar avisos.

| Hoje | Calendário | Dicas da bula |
| --- | --- | --- |
| ![Hoje](android-hoje.png) | ![Calendário](android-calendar.png) | ![Dicas da bula](android-tips.png) |

[Boas-vindas](android-welcome.png) · [Pausa](android-pause.png)

## Como usar

1. Instale o APK em um celular com Android 8 ou mais recente e Android System WebView atualizado. A versão foi testada no emulador Android 15.
2. Informe a data e a hora da inserção ou retirada. Para o primeiro uso, indique a data prevista conforme sua orientação profissional. Confira o esquema prescrito antes de salvar.
3. Permita notificações e confira o acesso a alarmes exatos em [Ajustes](android-settings.png). Crie uma consulta de teste para alguns minutos à frente e coloque o app em segundo plano. Os alertas podem atrasar ou falhar. Confira os horários ao mudar de fuso.
4. Em **Hoje**, registre o que aconteceu. Um alerta não confirma uma ação. Use a seta **Desfazer** para voltar uma alteração e **Calendário → Histórico** para corrigir datas. Uma saída temporária do anel e uma troca têm registros separados.
5. Em **Ajustes → Estoque**, acompanhe a quantidade de anéis de reserva e use o diário para anotar humor, fluxo, consultas e observações.

## Widget e acessibilidade

Em **Ajustes → Tela inicial → Adicionar widget**, confirme a inclusão no Android. Também é possível manter pressionada uma área livre da tela inicial e abrir **Widgets**. O [widget ampliado](android-widget.png) mostra a ação prevista, a data e o horário. Reduza a largura para exibir só a contagem. Toque para abrir **Hoje**. O widget não confirma ações nem exibe o diário. O Android pode adiar a atualização do widget.

Toque na contagem para repetir a animação. As transições acompanham a preferência do sistema para reduzir animações. Você pode registrar uma ação sem esperar a animação terminar.

## Informações de saúde

Este é um projeto independente de registro pessoal. **Não avalia proteção contraceptiva.** A orientação clínica ainda precisa de validação independente. Confira as datas com sua prescrição. Em caso de atraso, saída do anel ou dúvida, procure orientação profissional.

Para ler **Dicas da bula do NuvaRing®**, toque no livro em **Hoje** ou abra as dicas em **Ajustes** e na configuração inicial. Os resumos ficam disponíveis sem internet. Cada referência abre a [bula brasileira da Organon](https://www.organon.com/brazil/wp-content/uploads/sites/33/2023/06/nuvaring_bula_paciente.pdf) em outro aplicativo. Ler uma dica não modifica o ciclo.

## Privacidade

Os registros ficam no armazenamento privado do aplicativo no celular, sem cópia automática na nuvem. O app não pede acesso à internet. Desinstalar ou limpar os dados apaga o histórico. O aplicativo não tem senha própria. Proteja o acesso ao celular e evite dados sensíveis em mensagens personalizadas de notificação.

## Compilação e testes

Use Bash, JDK 17, Android SDK Platform 36, Build Tools 36.0.0, zip e OpenSSL. Defina JAVA_HOME e ANDROID_HOME. O script empacota a interface local e a integração Java com o Android. A primeira execução cria uma chave de assinatura privada no diretório irmão .madu-signing. Para definir outro local, use MADU_KEYS. Guarde sua chave fora do repositório. Atualizações precisam da mesma assinatura.

```sh
./build.sh
python3 tests/browser.py
```

O segundo comando usa Python com Playwright e Chromium. Ele verifica a agenda, alterações, lembretes simulados, estoque, diário, dicas e telas pequenas. Veja também as [instruções de teste no emulador](TESTING.md).
