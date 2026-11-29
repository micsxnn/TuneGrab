# Status da migração para Compose (handoff)

Data: 2026-11-29 · Repo: micsxnn/TuneGrab (workspace `TuneGrab-stable/`)

## Contexto

Pedido do autor: "componentes do Android 15, tipo o Android Harness" → migrar a UI para
Jetpack Compose com Material 3, tela por tela, dentro dos fragments existentes (sem
trocar a navegação por NavHost). Build SOMENTE na CI (nunca local). Após cada fase:
push em main, esperar CI verde e criar release por tag `v*` seguindo o modelo antigo
(`softprops/action-gh-release` + `RELEASE_NOTES.md` + APK assinado + SHA256SUMS).

## Restrição dura deste repo

`gradle/verification-metadata.xml` com `--dependency-verification strict` + step
"Dependency lock must remain unchanged". **Não adicionar dependência nenhuma** sem
atualizar os hashes (ex.: `material3:1.5.0-alpha29` puxaria graphics-shapes,
material3-ripple etc. — deixei de fora por isso). Usar só o que já está no lock:
Compose BOM 2026.06.01, material3 1.4.0, ui, activity-compose, viewmodel-compose.

Por isso, NÃO usar `Icons.Filled.*` (material-icons não está no lock) — usar
`painterResource(R.drawable.ic_*)` com os drawables existentes. NÃO usar
`collectAsStateWithLifecycle` (lifecycle-runtime-compose fora do lock) — usar
`collectAsState()` do runtime. `LinearProgressIndicator(progress = Float)` (API do
1.4, não a lambda do 1.5).

## Feito (CI verde, releases publicadas)

- **Tema Compose** em `theme/` (Color/Type/Theme): paleta dourada espelhando
  colors.xml, Poppins, darkColorScheme. Sem Monet (identidade da marca).
- **targetSdk 35** (edge-to-edge já existia via ui/SystemBars.kt da v0.22.31).
- **DownloadsScreen.kt** (v0.23.0): Central de Downloads em Compose — FilterChip,
  cards de estado, progresso, todos os intents preservados. Fragment virou casca
  ComposeView. Release v0.23.0 publicada.
- **FavoritesScreen.kt** (v0.23.1): aba Favoritos em Compose — `FavoritesStore.Fav`
  (url/title/author/durationSec/isVideo), favorito local (content://|file://) toca
  direto, remoto volta pro fluxo do Início via `MainActivity.openPlayFor`/
  `openDownloadFor`, contador no cabeçalho, reload em onResume via `key(refreshKey)`.
  Release v0.23.1 publicada.

## Em andamento (WIP)

- **SettingsScreen.kt** — arquivo parcial salvo em `docs/wip/SettingsScreen-WIP.kt.txt`
  (~440 linhas). Já prontos: imports, constantes de página, `SettingsScreen`
  (root + header de detalhe), `DetailHeader`, `SettingsRoot`, `CatRow`, `AutoplayRow`
  (com PlaybackService.autoplayOverride = null), `SectionTitle`, `OptionRow`,
  `SwitchRow`, `HelpDialog`, `PageDownloads` (SAF via OpenDocumentTree +
  takePersistableUriPermission + SaveLocation, switch de dados móveis).
  **Faltam**: `PageAudio` (radios MP3 320/256/192/128 + M4A best/small via
  FormatPrefs), `PageVideo` (2160/1440/1080/720/480/360), `PagePlayer` (switch
  visualizer), `PageYoutube` (status da conta via YtCookies.has + diálogo
  conectar/desconectar + abrir aba), `PageHelp` (abre OnboardingActivity com
  EXTRA_FROM_SETTINGS), `PageUpdate` (UpdateChecker.check(force=true) + status +
  leva pro Início), `PageAbout` (versão + "feito por Micael San"). Todos os strings
  já existem em strings.xml (set_cat_*, set_row_*, q_mp3_*, q_video_*, v_sub_*,
  update_*, about_*, acc_*, settings_folder* — exceto `settings_folder_change`, que
  NÃO existe; usar outro string ou adicionar um novo).
- Depois: trocar `SettingsFragment` pela casca ComposeView (mesmo padrão dos outros)
  e commitar.

## Falta (ordem sugerida)

1. Terminar Settings (WIP acima) + release v0.23.2.
2. LibraryFragment (1421 linhas + LibraryFolders 762 — a maior; manter `AndroidView`
   dos diálogos Material se necessário).
3. HomeFragment (fluxo de download, LedTextView via AndroidView) e SearchFragment.
4. YoutubeFragment (WebView via AndroidView, preservar YtCookies.captureFromWebView).
5. Player/Letras: mantê-las como activities, só trocar setContentView por setContent.

## Padrão da casca de fragment

```kotlin
class XFragments : Fragment() {
    override fun onCreateView(...) = ComposeView(requireContext()).apply {
        setContent { TuneGrabTheme { XScreen(...) } }
    }
}
```

Callbacks que navegam usam `(activity as? MainActivity)?.openTab(R.id.navX)`.
Cuidado com stdout do shell (engole saída às vezes — preferir `git status -sb`,
`file_info` ou redirecionar para arquivo). Logs da CI: baixar zip via
`GET /actions/runs/{id}/logs` com o token do gh, extrair com python-zipfile
(o unzip nativo falha), e ler o step `*_Unit tests.txt`/`*_Run JVM tests.txt`.
