# Sumire アーキテクチャ & 開発ガイド

本書は、日本語 IME アプリ **Sumire** の保守・機能拡張を行う開発者および AI エージェント向けのアーキテクチャ設計書です。

---

## 1. アプリ概要と基本方針

- **単一モジュール構成 (`:app`)**: `settings.gradle.kts` は `:app` のみを含み、機能追加や拡張もすべて `:app` モジュール内で完結させます。
- **Jetpack Compose (Material Design 3)**: キーボード UI（`SumireKeyboardPanel`）および設定・辞書ハブ・サンドボックス等のアプリ画面はすべて Jetpack Compose で実装しています（従来の XML View 構成は使用しません）。
- **ネットワーク権限ゼロ（完全オフライン動作）**: `app/src/main/AndroidManifest.xml` が宣言する権限は `android.permission.VIBRATE` のみです。`INTERNET` 権限や外部通信は追加しません。
- **変換エンジンとオフライン辞書**: バンドル済みの日本語 LOUDS 辞書（`system/`）・品詞テーブル（`pos_table.dat`）・接続行列（`connectionId.dat.zip`）・英語 LOUDS 辞書（`english/`）を用いた `ConnectionMatrix` N-best Viterbi ビーム探索（`ViterbiLatticeConverter`）により長文節変換と英語補完を行います。拡張候補（かな読み日時変換など）は通常候補の後方へ重複除去して追加します。
- **第三者商標の不使用**: UI 文言、設定項目名、コード識別子（クラス名・パッケージ名・リソース名・テスト名）に第三者 IME 等の商標を使用しません。

---

## 2. ディレクトリ・責務マップ

ルートパッケージは `com.kazumaproject.markdownhelperkeyboard` です。

### 2.1 コア層（アプリ・IME・キーボード UI・設定・変換）

| コンポーネント | パス | 主な責務 |
| --- | --- | --- |
| `IMEService` | `ime_service/IMEService.kt` | Android の `InputMethodService` 本体。`KeyboardController` と `SumireKeyboardPanel` をホストし、`AndroidInputConnectionAdapter` 経由で `InputConnection` / `EditorTextConnection` を提供。`EditorInfo.inputType` に基づく数字キーボード自動切替も制御。 |
| `SumireViewModel` | `ui/SumireViewModel.kt` | アプリ内入力テスト欄（サンドボックス用 `ImeTarget` 実装）および設定・辞書・カスタム配列・クリップボード履歴の状態管理。 |
| `KeyboardController` | `keyboard/KeyboardController.kt` | システム IME とアプリ内サンドボックスが共有するキーボード状態コントローラ（`KeyboardUiState`, `DrawerTab`, `ImeTarget`）。入力処理、変換連携、モード切替/循環（`cycleMode`, `setMode`）、数字キーボード切替（`toggleNumberPad`）、削除ジェスチャ（`onDeleteGesture`）、記号履歴記録を担当。 |
| `SumireKeyboardPanel` | `keyboard/SumireKeyboardPanel.kt` | Compose 製キーボード UI 全体。`CandidateStripBar`、面単位ヒットテストを行う `KeyboardTouchSurface` / `Modifier.registerSurfaceKey`、各入力グリッド（`TenKeyFlickGrid`, `NumberPadGrid`, `QwertyKeyboardGrid`, `GojuonKeyboardGrid`, `CustomFreeFlickGrid`）、`FlickKeyButton`、`PetalKeyButton` / `PetalRadialOverlay`、`DeleteActionKey`、`ActionKey`、`KeyboardUtilityDrawer` を統合。 |
| `JapaneseConversionEngine` | `converter/engine/JapaneseConversionEngine.kt` | かな漢字変換・予測・候補統合の中核。`LoudsDictionary`、`ConnectionMatrix`、`RomajiConverter`、`FormulaEngine`、`DateCandidateGenerator`、`ConverterNativeBridge` と連携し、末尾フック経由で拡張候補を重複除去のうえ追加。 |
| `SumirePreferences` | `data/prefs/SumirePreferences.kt` | DataStore による設定永続化（`SumireSettings`, `KeyboardInputMode`, `TenKeyInputStyle`, `TenKeyLeftKeyAction`, `ENABLED_MODES`, `RECENT_SYMBOLS_JSON`, タッチオフセット値など）。 |
| `SumireDatabase` / `SumireRepository` | `data/db/`, `data/SumireRepository.kt` | Room データベースおよびリポジトリ（クリップボード履歴、候補順序上書き、ユーザー辞書、定型文、学習語、カスタム配列）。 |
| `SettingsScreen` ほか画面群 | `ui/screens/` (`StudioHomeScreen.kt`, `SettingsScreen.kt`, `DictionaryHubScreen.kt`, `CustomLayoutsScreen.kt`, `ClipboardScreen.kt`) | アプリ本体 UI、テーマ設定、入力方式・オフセット・入力モード有効/無効・テンキー左下ボタン設定、辞書・カスタム配列編集画面。 |
| 補助機能ドメイン | `candidate_order/`, `clipboard_history/`, `dictionary_override/`, `kana_typo/` | 候補順序調整、クリップボード履歴管理、辞書カテゴリ上書き、かな誤入力保護。 |

### 2.2 拡張機能ロジック（`custom_extensions/`）と対応ユニットテスト（`app/src/test/`）

すべての拡張ロジックは Android SDK 非依存の純粋 Kotlin として `custom_extensions/<feature>/` に分離し、対応する JUnit 4 テストを `app/src/test/java/com/kazumaproject/markdownhelperkeyboard/` 配下に配置しています。

| 機能ID / 概要 | 実装クラス (`custom_extensions/` 等) | 対応ユニットテスト (`app/src/test/...`) | 主な役割 |
| --- | --- | --- | --- |
| **M1** 削除キー 2段階フリック＋一括削除・長押し連続削除・Undo | `custom_extensions/flick/DeleteKeyTwoStageDetector.kt` (`DeleteKeyTwoStageDetector`, `DeleteKeyFlickStage`)<br>`custom_extensions/delete/FullDeleteController.kt` (`FullDeleteController`, `EditorTextConnection`, `EditHistoryEntry`)<br>`custom_extensions/delete/BackspaceGestureCoordinator.kt` (`BackspaceGestureCoordinator`, `DeleteHapticType`)<br>`custom_extensions/delete/KeyRepeatSpec.kt` (`KeyRepeatSpec`) | `custom_extensions/flick/DeleteKeyTwoStageDetectorTest.kt`<br>`custom_extensions/delete/FullDeleteControllerTest.kt`<br>`custom_extensions/delete/BackspaceGestureCoordinatorTest.kt`<br>`custom_extensions/delete/KeyRepeatSpecTest.kt` | 第1段階（100文字/100語単位削除）と第2段階（全削除）のしきい値判定、バッチ削除と Undo 履歴復元、削除・カーソルキー長押し連打タイミング定義。 |
| **M2** かな読み日時変換＋相対日付語彙 | `custom_extensions/datetime/KanaReadingDateTimeConverter.kt` (`KanaReadingDateTimeConverter`, `KanaDateTimeItem`, `KanaDateTimeKind`)<br>`converter/engine/DateCandidateGenerator.kt` | `custom_extensions/datetime/KanaReadingDateTimeConverterTest.kt`<br>`custom_extensions/datetime/DateCandidateGeneratorTest.kt` | かな行→数字マッピングによる日付・時刻候補生成（通常変換候補の後方に「日付→時刻」順で重複除去して追加）。 |
| **M3** タッチ位置オフセット補正 | `custom_extensions/touch/TouchOffsetResolver.kt` (`TouchOffsetResolver`, `TouchPoint`, `KeyHitBounds`) | `custom_extensions/touch/TouchOffsetResolverTest.kt` | `KeyboardTouchSurface` 上で各キー矩形に対して初期押下座標へ `touchOffsetXDp` / `touchOffsetYDp` を適用したヒット判定を実施。 |
| **花びら入力** 放射状一筆書き入力 | `custom_extensions/petal/PetalGestureResolver.kt` (`PetalGestureResolver`, `PetalZone`, `PetalStageLayout`, `PetalKeyMaps`, `PetalGestureState`) | `custom_extensions/petal/PetalGestureResolverTest.kt` | 上側5花びら＋中央＋下部修飾セクタ（既定左段追跡＋下方向で濁点/小書き、修飾後の中央戻りで半濁点/っ確定）を用いた放射状入力とヒステリシス判定。`TenKeyInputStyle` で標準5方向と切替。 |
| **M5** 絵文字・顔文字・記号ドロワー＋最近履歴 | `custom_extensions/symbol/SymbolCatalog.kt` (`SymbolCatalog`, `SymbolCategory`, `SymbolGenre`)<br>`custom_extensions/symbol/RecentSymbolHistoryManager.kt` (`RecentSymbolHistoryManager`, `RecentSymbolEntry`) | `custom_extensions/symbol/SymbolCatalogTest.kt`<br>`custom_extensions/symbol/RecentSymbolHistoryManagerTest.kt` | `最近 / 絵文字(8ジャンル・700種以上) / 顔文字 / 記号 / 定型文 / クリップボード / Markdown` タブとジャンル定義、最大件数・重複排除付き履歴管理（DataStore 永続化）および長押し1件削除。 |
| **M6** 数字専用キーボード＋テンキー整理 | `custom_extensions/numpad/NumberPadSpec.kt` (`NumberPadLayout`, `NumberPadKeySpec`)<br>`custom_extensions/numpad/NumberPadCoordinator.kt` (`NumberPadCoordinator`, `NumberPadState`) | `custom_extensions/numpad/NumberPadCoordinatorTest.kt` | 配列モードとは独立した `isNumberPadActive` によるワンタップ往復、半角/全角切替、補助記号フリック、`TenKeyLeftKeyAction`（既定 `123` / `かな`）、`EditorInfo` 自動切替。 |
| **M7** 入力モード有効/無効・循環制御 | `custom_extensions/mode/InputModeManager.kt` (`InputModeManager`) | `custom_extensions/mode/InputModeManagerTest.kt` | 有効モードのみへの `cycleMode()` 循環、無効モードへの切替ガード、全モード無効化を防ぐ最低 1 モード保護およびフォールバック解決。 |
| **カスタムテーマ** 3色ユーザープロファイル | `custom_extensions/theme/CustomThemeColorProfile.kt` (`CustomThemeProfile`, `CustomThemeColorSlot`, `CustomThemePaletteBuilder`) | `custom_extensions/theme/CustomThemeColorProfileTest.kt` | 背景色・キー色・アクセント色の 3 色ユーザープロファイル管理、HEX 解析、コントラスト安全性を保った `KeyboardSkinPalette` 導出。 |
| **QWERTY 数字・記号レイヤー** | `custom_extensions/qwerty/QwertyLayoutSpec.kt` (`QwertyLayoutSpec`, `QwertySubMode`, `QwertyAbcOffRomajiBehavior`) | `custom_extensions/qwerty/QwertyLayoutSpecTest.kt` | QWERTY 上部の `1〜0` 数字行、2 ページ記号配列、最下段アクション配列、ローマ字オフ時の ABC 切替ポリシー。 |
| **キーボード位置・片手モード** | `custom_extensions/position/KeyboardPositionSpec.kt` (`KeyboardPositionSpec`, `KeyboardHorizontalAlignment`, `OneHandedMode`, `KeyboardPositionInsets`, `ResolvedKeyboardPosition`) | `custom_extensions/position/KeyboardPositionSpecTest.kt` | ナビゲーション・ジェスチャー回避用の下部持ち上げ余白・左右余白・水平配置および片手モード（左右切替・52dpガター）解決。 |
| **12キートグル＋フリック入力** | `custom_extensions/tenkey/TenKeyToggleEngine.kt` (`TenKeyToggleEngine`, `ToggleTapResolution`, `ToggleCommitAction`) | `custom_extensions/tenkey/TenKeyToggleEngineTest.kt` | `フリック＋トグル` 方式の同一キー連打サイクル（あ→い→う→え→お）、タイムアウト・フリック・`→` カーソル送り確定ロジック。 |
| **長文 Viterbi 変換・ライブ変換・空白ポリシー・候補操作** | `custom_extensions/conversion/ViterbiLatticeConverter.kt` (`ViterbiLatticeConverter`)<br>`custom_extensions/conversion/LiveConversionPolicy.kt` (`LiveConversionPolicy`)<br>`custom_extensions/conversion/SpaceCharacterPolicy.kt` (`SpaceCharacterPolicy`)<br>`custom_extensions/conversion/ConversionSegmentAdjuster.kt` (`ConversionSegmentAdjuster`)<br>`custom_extensions/conversion/CandidateDisplaySpec.kt` (`CandidateDisplaySpec`) | `custom_extensions/conversion/ViterbiLatticeConverterTest.kt`<br>`custom_extensions/conversion/LiveConversionPolicyTest.kt`<br>`custom_extensions/conversion/SpaceCharacterPolicyTest.kt`<br>`custom_extensions/conversion/ConversionSegmentAdjusterTest.kt`<br>`custom_extensions/conversion/CandidateDisplaySpecTest.kt` | `ConnectionMatrix` 連動 N-best ビーム探索・先頭文節部分候補抽出、ライブ変換プレビュー＆Enter確定・ローマ字入力時の生英字候補、かなモード空白判定、文節伸縮、候補欄 1段/2段切替・下フリック拡張・右スワイプ末尾ジャンプ判定。 |
| **定型文・認証情報スニペット** | `custom_extensions/snippet/QuickSnippetSpec.kt` (`QuickSnippetSpec`, `QuickSnippetCategory`, `SnippetDraftState`) | `custom_extensions/snippet/QuickSnippetSpecTest.kt` | `記・絵` 内の `定型文` タブ向けカテゴリ（メール・パスワード・住所等）、最近使った順（MRU）タブ整理、クリップボード/ドラフト入力からの登録正規化、機密項目のマスク表示判定。 |
| **入力プライバシー・機密保護** | `custom_extensions/privacy/InputPrivacyPolicy.kt` (`InputPrivacyPolicy`, `InputPrivacyState`)<br>`custom_extensions/privacy/SensitiveTemplateCipherCodec.kt` (`SensitiveTemplateCipherCodec`)<br>`data/security/AndroidKeystoreTemplateCipher.kt` | `custom_extensions/privacy/InputPrivacyPolicyTest.kt`<br>`custom_extensions/privacy/SensitiveTemplateCipherCodecTest.kt` | パスワード欄および `IME_FLAG_NO_PERSONALIZED_LEARNING` の判定、機密定型文の `ENC_V1:` エンベロープ（純粋 Kotlin Base64）・Android Keystore AES-256-GCM 暗号化、平文 JSON エクスポート除外判定。 |

---

## 3. 今後の変更ルール（必須遵守事項）

新しい機能の追加や既存機能の改修を行う際は、必ず以下の 5 ルールに従ってください。

1. **純粋 Kotlin 分離と JUnit 4 テストの作成**
   - 新規ロジック・状態判定・計算処理は、必ず `app/src/main/java/com/kazumaproject/markdownhelperkeyboard/custom_extensions/<feature>/` 配下に Android SDK 非依存の純粋 Kotlin クラスとして分離してください。
   - 対応する JUnit 4 ユニットテストを `app/src/test/java/com/kazumaproject/markdownhelperkeyboard/custom_extensions/<feature>/` に必ず追加してください。

2. **タッチオフセット補正と相対ドラッグ変位の厳格な分離**
   - 初期押下時のキー確定に使うオフセット補正（`TouchOffsetResolver` による `touchOffsetXDp` / `touchOffsetYDp` シフト）と、二段階削除（M1）・通常フリック・花びら入力で用いる相対ドラッグ変位 `(current - rawDown)` を **絶対に混同しないでください**。
   - 押下開始後に方向やゾーンを判定する際は、必ず生座標同士の差分 `(current - rawDown)` を用い、初期オフセット補正を二重適用しないこと。

3. **実 IME とアプリ内サンドボックスの共通動作保証**
   - システム IME（`IMEService`）とアプリ内サンドボックス（`SumireViewModel`）は共通の `KeyboardController`・`SumireKeyboardPanel`・`SumirePreferences` を使用しています。
   - `ImeTarget` や `EditorTextConnection` を含む入出力・状態更新を変更する場合は、必ず `IMEService` と `SumireViewModel` の双方で同じ振る舞いになるよう実装・確認してください。

4. **上流リポジトリ (`KazumaProject/JapaneseKeyboard`) からの `git merge` 禁止**
   - 本リポジトリは単一モジュール `:app` および Jetpack Compose へ再構築済みであり、上流リポジトリ（マルチモジュール・XML View 構成）とは構造的に互換性がありません。
   - **`git merge` 等による自動統合は厳禁** です。`.github/workflows/watch-upstream-releases.yml` が通知する上流リリースを確認したうえで、辞書データ更新や取り込みたい入力 UX のみを人間または AI が個別・手動で `custom_extensions/` 等へ移植してください。

5. **変更後の必須検証コマンド**
   - コード変更・機能追加を行った際は、必ずリポジトリルートで以下のコマンドを実行し、APK ビルド・全ユニットテスト・Android Lint がすべて成功することを確認してください。

   ```bash
   ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug --no-daemon
   ```
