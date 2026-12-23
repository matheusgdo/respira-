# Diário da versão

## 1.0

Primeira implementação do ciclo diário, com notificações e um widget. Guardava apenas a última confirmação.

## 2.0

- A confirmação passou a ser registrada por data, com migração da última informação disponível.
- Entraram calendário, percentual mensal, média e sequência de dias.
- O alarme ganhou adiamento e uma mensagem editável. A tela ganhou temas, cores e duas opções de widget.
- O controle de estoque ficou manual para evitar presumir a quantidade usada em cada confirmação.
- O aplicativo passou a exportar relatórios e a validar backups antes de combinar dados.
- A API de PDF do Android não abriu no ambiente de simulação. A versão final usa um gerador em Java com texto selecionável.

## 2.1

- A rotina diária passou a descontar uma quantidade configurável de jatos, incluindo confirmações feitas pelos widgets e notificações.
- Cada cadastro eventual tem controle separado de estoque e validade. A pessoa registra a quantidade já usada.
- Os alertas passaram a ter faixas de vencimento, inclusive para itens sem uso recente.
- Os relatórios passaram a distinguir tipos de uso e quantidades. As estatísticas diárias mantêm o mesmo significado.
- A migração preserva os registros antigos sem descontos retroativos. O backup 2.1 inclui os cadastros extras. A restauração aceita também arquivos 2.0.
- Os testes cobrem a atualização, toques repetidos, correções manuais, reversões, alertas, restauração e separação dos registros.

## Verificações

O APK original foi compilado com as ferramentas Android SDK 36, fora do Gradle. O projeto Gradle foi preparado para estudo no Android Studio. Os testes de agendamento rodam em Java puro. A suíte Android em `app/src/test` foi executada com Robolectric em Android 14 e 15 simulados. O relatório foi renderizado com dados fictícios em duas páginas. A assinatura foi comparada com a da versão anterior.

## Testes no celular

1. Atualize mantendo a versão anterior instalada e confira o registro mais recente.
2. Teste a notificação nos ajustes. Esse teste não grava uma confirmação.
3. Confira as opções de som e vibração do sistema e a autorização dos alarmes.
4. Teste os dois tamanhos de widget. Confira se o toque real de confirmação muda os dois.
5. Crie um backup em uma pasta privada. Use uma instalação de desenvolvimento separada para experimentar a restauração sem mexer na rotina principal.
