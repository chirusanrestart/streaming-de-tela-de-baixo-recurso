# StreamLite

Projeto Android para transmitir mídia do celular para uma TV pela rede local, sem depender de captura ou espelhamento da tela.

> **Estado atual:** fundação inicial. A interface e os contratos de domínio estão sendo preparados; descoberta de dispositivos, servidor de mídia e reprodução ainda não estão implementados.

## Objetivo

O celular encontra ou recebe uma fonte de mídia, prepara o formato quando necessário e disponibiliza o fluxo para um receptor na TV. A TV reproduz a mídia enquanto o celular funciona como navegador, servidor e controle remoto.

## Princípios

1. **Direct Play primeiro:** não converter mídia que a TV já consegue reproduzir.
2. **Remux antes de transcode:** quando o problema for apenas o contêiner, reorganizar os fluxos sem recodificar.
3. **Transcode opcional:** conversão em tempo real, preferencialmente por codecs de hardware do Android, somente quando necessária e habilitada.
4. **Buffer pequeno e adaptativo:** usar RAM primeiro e disco como complemento limitado, sempre respeitando a memória disponível e uma reserva de armazenamento.
5. **Sem screen capture no caminho principal:** a tela do app é a interface de controle, não a origem do vídeo.

## Arquitetura planejada

- `app`: aplicação e interface Android.
- `media`: modelos de mídia e planejamento Direct Play / remux / transcode.
- `buffer`: política de orçamento e armazenamento temporário.
- `casting`: descoberta de receptores e sessões de transmissão.
- `server`: servidor HTTP local para entregar mídia à TV.
- `remote`: comandos de reprodução e sincronização.
- `browser`: navegador integrado e adaptadores de extração de mídia.

Os módulos começam com contratos pequenos. Implementações de rede, codecs e armazenamento serão adicionadas em etapas e testadas separadamente.

## Build

Abra o projeto no Android Studio com suporte ao Android Gradle Plugin 9.5.x e Gradle 9.6.x, usando JDK 17. Depois execute a tarefa `assembleDebug`.

## Próximas etapas

1. Validar o build Android e a tela inicial.
2. Implementar descoberta de receptores na rede local.
3. Implementar servidor HTTP local com streaming progressivo e suporte a solicitações de intervalo (`Range`).
4. Criar um receptor/player compatível na TV.
5. Implementar buffer híbrido com limites e limpeza garantidos.
6. Adicionar remux e, por último, transcode de hardware em tempo real.

Nenhuma etapa posterior deve assumir suporte de codec, contêiner ou protocolo sem consultar as capacidades reais do receptor.
