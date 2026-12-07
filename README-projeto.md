# GlobalVision TV Ultimate 2.1.7 - Android / Google TV
Update of the owner's supplied 2.1.3 Android project. Package: com.globalvision.ultimate.android.
The GlobalVision, LumaPlay and FenixFlix interfaces and catalog providers are retained.

## Transmitir para a TV — 2.1.7
O botão Transmitir está no seletor, nos três perfis (GlobalVision, LumaPlay, FenixFlix) e no reprodutor nativo. No celular, toque nele, escolha Google Cast / Chromecast ou Smart TV · DLNA, selecione a TV e depois abra um vídeo. Você também pode conectar enquanto já está reproduzindo. O vídeo local só é pausado depois que o comando de carregamento remoto é aceito.
A tela de controle permite reproduzir/pausar, buscar em VOD quando suportado, ajustar volume quando a TV permite, trocar fonte e mudar canal/episódio. O histórico e o ponto retornam ao perfil ao sair dos controles abertos pelo reprodutor. Voltar mantém a transmissão; Desconectar encerra o vídeo remoto. Na TV, o controle de canais mantém a fila nativa do LumaPlay. Nos demais perfis, Anterior/Próximo retorna ao controlador de catálogo para resolver o item seguinte.
Google Cast usa o Sender SDK 22.1.0 e o receptor padrão oficial. Precisa dos Serviços do Google Play e de uma TV/receptor Google Cast. DLNA usa descoberta SSDP, descrição MediaRenderer e comandos AVTransport/RenderingControl; não usa espelhamento. A TV precisa oferecer MediaRenderer, e não apenas servidor DLNA. Celular e TV devem estar na mesma rede sem isolamento de clientes.
Fontes HTTP/HLS que exigem cabeçalhos podem passar por um relay local do celular, com notificação de transmissão. Nesse caso, mantenha o celular ligado e conectado; não force o encerramento do app. O relay aceita somente o endereço da TV selecionada e URLs/tokens da sessão. Credenciais não são repassadas a outro domínio. Não exige servidor pago.
A compatibilidade final depende dos formatos/codec da TV e da disponibilidade da fonte. HLS/MP4 comuns são os alvos principais. DASH com cabeçalhos personalizados é recusado com orientação para escolher outra fonte; não há transcodificação, bypass de DRM ou garantia de reprodução universal. HTTP 403/401 real continua dependendo do provedor. Fontes e arquivos precisam permitir acesso pelo receptor ou pelo relay.

## LumaPlay category browser and live TV
Films, series, anime and doramas now use a scrollable category column with a searchable poster grid. Live TV uses All channels, Favorites, History and provider categories with channel counts. Selecting a channel opens native preview mode with a channel list at left, the playing video at right and current/next EPG below. The fullscreen control expands the same player. In fullscreen, OK opens the channel panel without returning to the catalogue or releasing playback. Selecting another channel changes its source within that same Activity. Selecting the current channel expands fullscreen. Back in fullscreen opens the panel; Back in the panel returns to the catalogue.
The EPG is fetched from the existing provider mapping and MeuGuia.tv, checked against the selected channel and interpreted in the Sao Paulo timezone. Channels without published schedules display that state explicitly. The fullscreen channel/program notice hides after five seconds.
Artwork requests in LumaPlay and FenixFlix use a bounded native image cache. HTML error responses are not saved as images. Missing LumaPlay covers can be enriched using the owner's TMDB configuration without requiring focus first. The FenixFlix detail poster now uses the same image path as its grid/background artwork.

## Playback change
The native player now uses a translucent bottom control panel: title, playback status, time/progress, previous/next, ten-second skips, play/pause, audio, subtitles, source, hide controls, aspect ratio, VLC and close. The panel hides after five seconds during playback; OK, arrows or touch show it again. Small screens can scroll the button row horizontally.
Provider headers are preserved, including FenixFlix top-level headers. Playback no longer requires a separate HEAD/Range probe. Unknown-extension HLS/DASH can be detected from the actual response and retried with its manifest type. A failed source advances automatically, bounded by six attempts and sixty seconds after the first failure. Every source remains available through manual selection.
A real provider HTTP 401/403 denial cannot be repaired by changing control layout; the app can try another published source or show the error and VLC/manual options. It does not fabricate authorization headers or bypass server permissions.

All three profile launch paths now open NativePlayerActivity, using AndroidX Media3 / ExoPlayer 1.5.1 and its native PlayerView video surface.
The WebView remains the catalogue interface; it no longer starts the selected media while native playback is open.
Native controls include timeline/seek for VOD, source selection, audio/subtitles when the source provides tracks, next/previous channel or episode, and VLC.
Unsupported video tracks or audio without a rendered video frame trigger alternate-source recovery, followed by explicit VLC/retry/source options if recovery fails.
VLC is external and must be installed separately. Sources requiring headers are passed through the app's loopback relay for VLC.
Closing native playback returns progress to the existing profile history. Existing external torrent-HTTP engine requirements remain unchanged; no embedded torrent engine is added.
Google Cast and DLNA transmission are included in 2.1.7.

## Install
Install the new APK over the previous 2.1.3 / 2.1.4 / 2.1.5 / 2.1.6 APK compiled in this conversation. Its dedicated development signing key and application ID are preserved.
Do not uninstall or clear application data if you want to retain settings/history.
This is not a signed upgrade to an unrelated GlobalVision app with another package or certificate.

## Android Studio build
Use JDK 17, Android SDK Platform 35, Gradle wrapper 8.7 and AGP 8.5.2.
compileSdk 35 is required by Media3 1.5.1; targetSdk remains 34 and minimum Android API is 23.
./gradlew :app:assembleDebug
The owner's development signing configuration is included for compatible updates. Keep the source and signing key private.
For publication configure an appropriate private release workflow.

## Personal TMDB credential
The personal TMDB key is present only in the delivered APK, and removed from the delivered source ZIP.
Set the LumaPlay metadata default locally before a Gradle build, or supply LUMA_TMDB_KEY_FILE to scripts/build.sh; the manual builder injects it only into staged assets.
Never commit or publish personal credentials. Provider media URLs are retained from the supplied project.

## Verification
MainActivity and NativePlayerActivity compiled against Android SDK; final DEX/resources and APK signature checked.
tests/cast-entry.cjs checks native cast entry buttons in all profiles and TV selector focus.
tests/CastProtocolTest.java exercises a simulated renderer and actual LAN relay sockets: discovery header/description parsing, SOAP commands/faults, DIDL metadata, HLS response sniffing, header/range forwarding, receiver scoping and CORS.
tests/luma-categories.cjs exercises category selection/filtering, channel queues, guide mode and selected-channel history.
tests/LiveAssetsTest.java verifies current/next EPG parsing, channel identity/aliases, timezone behavior, image cache reuse and rejection of HTML as artwork.
tests/PlayerPolicyTest.java verifies header merging, HLS/DASH response detection and bounded alternate-source recovery.
tests/NetworkSmoke.java exercises native HTTP text, HLS header rewriting and ranges.
tests/native-bridge.cjs executes actual playback code from all three profile controllers, verifying native hand-off, sources/headers, progress/resume and episode advancement without HTML video playback.
The JavaScript harness needs jsdom; adjust its local dependency require path or install jsdom to run elsewhere.
No physical Android/Google TV device is connected. Device decoder/media compatibility still needs confirmation on the affected stream and device.
