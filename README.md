# StreamLite

Aplicativo Android nativo para enviar mídia do celular à TV pela rede local, sem espelhar a tela.

## Primeiro protótipo funcional

- Seleção de vídeo pelo seletor de arquivos do Android.
- Servidor HTTP local no celular.
- Página HTML5 com player para abrir no navegador da TV.
- Streaming progressivo com suporte a `HEAD`, `GET` e solicitações de intervalo de bytes (`Range`).
- Token aleatório na URL de mídia para reduzir exposição acidental do arquivo.
- Nenhuma recodificação nesta etapa: o vídeo original é enviado diretamente.

## Como testar

1. Instale e abra o app Android.
2. Conecte celular e TV à mesma rede Wi-Fi.
3. Toque em **Selecionar vídeo**.
4. Copie o endereço exibido.
5. Abra esse endereço no navegador da TV.

A reprodução depende dos codecs e contêineres suportados pelo navegador/player da TV. Este protótipo ainda não faz descoberta automática, remux nem transcode. O servidor permanece ativo enquanto o processo do app estiver vivo.

## Build

Use Android Studio, JDK 17 e Gradle 9.6.0. Execute:

```sh
gradle :app:testDebugUnitTest :app:assembleDebug
```

## Próximas etapas

1. Mover o servidor para um serviço Android apropriado.
2. Descobrir receptores automaticamente (mDNS/SSDP conforme o protocolo).
3. Adicionar controle remoto e sessão de reprodução.
4. Implementar remux real.
5. Adicionar transcode opcional em tempo real via MediaCodec.
