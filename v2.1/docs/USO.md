# Guia de uso do Respira 2.1

Antes de atualizar a versão 2.0, salve uma cópia em **Dados → Criar backup em JSON**. Mantenha o app instalado e abra o APK com a mesma assinatura. Escolha **Atualizar**. A versão 2.1 usa o cadastro anterior como rotina diária, preserva os registros e só desconta jatos em novas confirmações. Confira os saldos e as validades após a instalação.

- **Hoje** reúne a confirmação, o próximo aviso e o calendário. Toque nas datas para consultar horários. Use a seta para ver o mês anterior. Se confirmou por engano, use **Desfazer confirmação** no mesmo dia.
- **Bombinhas** reúne uma rotina diária e vários cadastros eventuais. Cada item tem saldo, limite de estoque e validade próprios. Use **Informar validade** e **Editar e ver detalhes** para cadastrar os dados da embalagem e preencher o saldo restante em jatos. A tela inicial aponta as validades que faltam.
- **Jatos por confirmação** controla a baixa de estoque diária, inicialmente de 1 jato. O botão do app, o widget e a notificação compartilham a mesma confirmação. Dois toques no mesmo dia não duplicam o desconto. Alterar a quantidade só afeta as próximas confirmações.
- **Registrar uso eventual** pede quantos jatos já foram usados. Não há lembrete diário para essas bombinhas. Cada evento gera uma linha própria com horário e quantidade. Em detalhes, é possível desfazer o último registro eventual. Excluir um cadastro eventual conserva os registros antigos.
- **Ajustes** permite mudar o primeiro horário, o intervalo de 15 a 720 minutos e a mensagem. Também permite abrir os controles de som e vibração do Android, testar a notificação, escolher o tema e a cor e adicionar um widget 4 × 1 ou 2 × 2. O tamanho real depende da tela inicial.
- **Dados** exporta todo o histórico em PDF ou CSV e cria ou restaura um backup JSON.

O padrão é 8h, com repetições de hora em hora. O último aviso padrão é às 23h. Dispensar um aviso mantém as repetições. **Já usei hoje** encerra os lembretes de uso do dia. **Adiar 15 min** muda o próximo aviso e a contagem do intervalo recomeça a partir dele. A opção fica indisponível quando o adiamento ultrapassaria o dia. A meia-noite inicia um novo dia no fuso do aparelho.

### Estoque e validade

O aviso de estoque aparece quando o saldo chega ao limite configurado ou fica abaixo dele. Uma nova etapa avisa se o saldo chega a zero. O saldo nunca fica negativo. Sem saldo informado, o app registra os jatos sem calcular a quantidade restante. Se você corrigir o saldo ou restaurar um backup, uma reversão posterior respeitará o valor ajustado. Sem correção, desfazer devolve o desconto efetivamente aplicado.

A conferência de validade usa a data local do aparelho. As faixas de aviso começam a 30, 14, 7 e 1 dia, no vencimento e após a data. Ao cadastrar uma data próxima, o app usa a faixa atual. O painel mostra os dias restantes. Ao trocar o frasco, atualize o saldo e a data. Em **Bombinhas**, confira se os alertas de estoque e validade estão ativos. Eles podem continuar quando você pausar a rotina de uso. As notificações são verificadas a partir do primeiro horário configurado e precisam de permissão no Android. As datas impressas não são detectadas automaticamente.

O widget e as notificações podem mostrar nomes. Use nomes genéricos caso prefira discrição.

## Como interpretar os números

O aplicativo registra o instante em que a pessoa confirma. Não detecta a utilização real, não define doses e não recomenda reposição de doses esquecidas. Os saldos são estimativas e dependem do preenchimento inicial e de cada registro. As estatísticas do calendário usam exclusivamente as confirmações diárias. A lista do mês e os relatórios também mostram usos eventuais. As confirmações anteriores à 2.1 ficam sem quantidade.

- O percentual mensal divide os dias confirmados pelos dias transcorridos do mês desde o início do histórico, incluindo hoje. Dias com os avisos pausados entram nesse período. Uma confirmação antiga recuperada da versão 1.0 também entra por si só, sem preencher lacunas anteriores à migração.
- A média usa os minutos desde a meia-noite dos registros do mês. É uma média aritmética, que pode ser pouco representativa quando há horários próximos dos dois lados da meia-noite.
- A sequência conta os dias consecutivos a partir de hoje, ou de ontem se hoje ainda estiver em aberto. Ela atravessa os meses.
- Um dia sem confirmação indica ausência de registro. Uma confirmação diária adicional não altera o horário registrado.

## Privacidade e limites

O app funciona offline e não pede acesso à internet. O Android pode atrasar alarmes por economia de energia. Ative as notificações e, se desejar, o acesso a alarmes e lembretes nos ajustes. Forçar a parada pode interromper as notificações até que o app seja aberto novamente.

Os dados ficam nas preferências privadas do aplicativo. Desinstalar ou limpar os dados pode apagá-los. Faça um backup primeiro. O seletor do Android permite salvar em pastas locais ou em provedores que o usuário tiver configurado. Os arquivos exportados não têm senha. Guarde-os em local privado e fora do Git. O PDF usa fontes padrão com caracteres ocidentais. Use o CSV UTF-8 para preservar outros alfabetos e símbolos.

A restauração exige confirmação. O formato 2.1 substitui os cadastros, saldos e ajustes pelos do arquivo, cancela um adiamento pendente e combina os históricos. Backups 2.0 são aceitos e preservam cadastros eventuais existentes. Em conflito de datas, prevalece o registro que já está no celular. Os controles de som, vibração e permissões pertencem ao Android. Confira os ajustes e o estoque depois de restaurar.
