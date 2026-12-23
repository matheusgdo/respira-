# Guia de uso do Respira 2.0

Para atualizar uma instalação da versão 1.0, use um APK com o mesmo identificador e a mesma assinatura e escolha **Atualizar**. Mantenha a instalação anterior. O Respira importa a última confirmação disponível, o horário e o intervalo. A versão anterior não registrava um histórico completo.

- **Hoje** reúne a confirmação, o próximo aviso e o calendário. Toque nas datas para consultar horários. Use a seta para ver o mês anterior. Se confirmou por engano, use **Desfazer confirmação** no mesmo dia.
- **Bombinha** guarda o nome de uma bombinha, a validade e o saldo manual. Use os botões de mais e menos ou digite o saldo. Quando trocar o produto, atualize o cadastro. O histórico mantém o nome que constava na data de cada registro.
- **Ajustes** permite mudar o primeiro horário, o intervalo de 15 a 720 minutos e a mensagem. Também permite abrir os controles de som e vibração do Android, testar a notificação, escolher o tema e a cor e adicionar um widget 4 × 1 ou 2 × 2. O tamanho real depende da tela inicial.
- **Dados** exporta todo o histórico em PDF ou CSV e cria ou restaura um backup JSON.

O padrão é 8h, com repetições de hora em hora. O último aviso padrão é às 23h. Dispensar um aviso mantém as repetições. **Já usei hoje** encerra os lembretes de uso do dia. **Adiar 15 min** muda o próximo aviso e a contagem do intervalo recomeça a partir dele. A opção fica indisponível quando o adiamento ultrapassaria o dia. A meia-noite inicia um novo dia no fuso do aparelho.

O aviso de estoque aparece quando o saldo alcança ou fica abaixo do limite configurado. A validade gera avisos nos últimos 30 dias, na data e depois dela. Os alertas de estoque e validade são independentes da confirmação diária e só geram notificações com lembretes ativos. O nome da bombinha pode aparecer na tela inicial. Use um nome genérico se preferir.

## Como interpretar os números

O aplicativo registra o instante em que a pessoa confirma. Não detecta a utilização real, não define doses e não recomenda reposição de doses esquecidas. O contador é independente dos lembretes.

- O percentual mensal divide os dias confirmados pelos dias transcorridos do mês desde o início do histórico, incluindo hoje. Dias com os avisos pausados entram nesse período. Uma confirmação antiga recuperada da versão 1.0 também entra por si só, sem preencher lacunas anteriores à migração.
- A média usa os minutos desde a meia-noite dos registros do mês. É uma média aritmética, que pode ser pouco representativa quando há horários próximos dos dois lados da meia-noite.
- A sequência conta os dias consecutivos a partir de hoje, ou de ontem se hoje ainda estiver em aberto. Ela atravessa os meses.
- Um dia sem confirmação indica ausência de registro. Uma confirmação diária adicional não altera o horário registrado.

## Privacidade e limites

O app funciona offline e não pede acesso à internet. O Android pode atrasar alarmes por economia de energia. Ative as notificações e, se desejar, o acesso a alarmes e lembretes nos ajustes. Forçar a parada pode interromper as notificações até que o app seja aberto novamente.

Os dados ficam nas preferências privadas do aplicativo. Desinstalar ou limpar os dados pode apagá-los. Faça um backup primeiro. O seletor do Android permite salvar em pastas locais ou em provedores que o usuário tiver configurado. Os arquivos exportados não têm senha. Guarde-os em local privado e fora do Git. O PDF usa fontes padrão com caracteres ocidentais. Use o CSV UTF-8 para preservar outros alfabetos e símbolos.

A restauração exige confirmação. Ela substitui o cadastro, o saldo e os ajustes do aplicativo, cancela um adiamento pendente e combina os históricos. Em conflito de datas, prevalece o registro que já está no celular. Os controles de som, vibração e permissões pertencem ao Android. Confira os ajustes e o estoque depois de restaurar.
