# Sumire カスタムフォーク 設計仕様書（日本語版）

- **作成日**: 2026-12-08
- **ベースリポジトリ**: `https://github.com/KazumaProject/JapaneseKeyboard`（確認済みコミット: `a5932da`、`versionName "1.7.178"`、`versionCode 927`）
- **対象ビルドバリアント**: `liteStandardDebug` / `liteFdroidDebug`（推奨ビルドコマンド: `./gradlew :app:assembleLiteStandardDebug`, `./gradlew :app:testLiteStandardDebugUnitTest`, `./gradlew :app:lintLiteStandardDebug`）
- **本書の位置づけ**: 既存コードベース調査および要件確定事項に基づく実装仕様書。既存の変換精度・N-gram・辞書構築ロジック、および将来の花びら状入力拡張土台には手を加えない。

---

## 1. スコープと機能棚卸しサマリー

| ID | 機能名 | 判定 | 本仕様書での扱い | 関連する既存モジュール/クラス（確認済み） |
| :--- | :--- | :--- | :--- | :--- |
| **A** | 花びら状入力 | 土台あり | **今回対象外**（既存構造を非破壊維持） | `CustomAngleFlickController.kt`, `PopupMapInputController.kt`, `FlickGestureMath.kt`, `TenKeyHitTest.kt` |
| **B** | バックスペース二段階フリック | **部分的** | **M1 で実装**（短フリック維持＋長フリック全削除） | `IMEService.kt`, `TenKey.kt`, `FlickKeyboardView.kt`, `QWERTYKeyboardView.kt`, `FlickGestureMath.kt`, `EditHistoryEntry.DeleteCommittedText` |
| **C** | 濁点・半濁点・小文字フリック | 実装済み相当 | **対象外**（`小゛゜`＋`ToggleDakuten`＋修飾省略検索で充足） | `IMEService.kt` (`dakutenSmallLetter`), `KeyboardDefaultLayouts.kt`, `omission_search_preference` |
| **D** | かな行→数字の日付変換 | **未実装** | **M2 で実装** | `KanaKanjiEngine.kt` (`createTemporalDictionaryCandidates`) |
| **D2** | かな行→数字の時刻変換 | **未実装** | **M2 で実装** | `KanaKanjiEngine.kt`, `DateCandidateSettingsFragment.kt` |
| **E** | 今日・明日・今など＋ON/OFF | **部分的** | **M2 で実装**（「あす」追加＋D/D2/E ON/OFF 連携） | `KanaKanjiEngine.kt` L5163–5235, `DateCandidateComposer.kt` |
| **F** | 入力補助（定型文/辞書/感度/位置補正） | 位置補正のみ未実装 | **M3 でタッチ位置オフセットのみ実装**（他は実装済みでスキップ） | `TenKeyHitTest.kt`, `TenKey.kt`, `FlickKeyboardView.kt`, `AppPreference.kt` |
| **G** | 英語予測・かな→英単語 | 実装済み | **対象外（スキップ）** | `EnglishEngine.kt`, `GraphBuilder.kt` (`assets/english_reading/`) |

---

## 2. システムアーキテクチャ方針

1. **分離パッケージ原則**:
   - 新規ロジックは専用パッケージ（例: `core/src/main/java/com/kazumaproject/core/domain/flick/`、`app/src/main/java/com/kazumaproject/markdownhelperkeyboard/custom_extensions/`）に分離し、Android フレームワーク非依存の純粋 Kotlin クラスとして設計する。
   - `IMEService.kt`、`TenKey.kt`、`KanaKanjiEngine.kt` 等のコアファイルには最小限のフック呼び出しのみを追加し、`upstream` 追従時のマージコンフリクトを抑制する。
2. **将来の機能 A（花びら状入力）との非干渉**:
   - キーマップ定義（`keyMap`）・自由配置ポップアップ・放射状角度判定（`CustomAngleFlickController` / `CircularFlickDirection`）の構造を変更しない。
3. **セキュリティ・プライバシー・商標**:
   - `AndroidManifest.xml` に `INTERNET` 権限を追加しない。
   - 入力文字列・全削除バッファ・設定データは端末ローカルメモリおよび `SharedPreferences` のみに保持する。
   - UI 文言・ドキュメント・識別子に第三者商標を含めない。

---

## 3. 機能 B 仕様: バックスペースの二段階フリック操作（マイルストーン 1）

### 3-1. 基本動作マトリクス

| 操作 | 変換中（未確定文字あり / `isHenkan == true`） | 未確定文字なし | 振動仕様 |
| :--- | :--- | :--- | :--- |
| **左フリック（短い）** | **既存動作維持**（未確定文字クリア） | **既存動作維持**（カーソル前の1単語/設定記号を削除＋Undo記録） | 既存キーフィードバックに従う |
| **左フリック（長い）** | **未確定文字（および文節セッション・`stringInTail`）のみ削除**（確定文字は消さない） | **入力欄全体のカーソル前をすべて削除**（改行 `\n` を含む）＋Undo記録 | 長段階突入時に軽い振動（1回）／実行時は**1文字以上削除時のみ**強い振動 |
| **上フリック（短い）** | **既存動作維持**（何もしない） | **既存動作維持**（カーソル後の1単語/設定記号を削除＋Undo記録） | 既存キーフィードバックに従う |
| **上フリック（長い）** | **何もしない**（振動・Undo記録なし） | **入力欄全体のカーソル後をすべて削除**（改行 `\n` を含む）＋Undo記録 | 長段階突入時に軽い振動（1回）／実行時は**1文字以上削除時のみ**強い振動 |
| **下フリック** | **既存 Undo 動作維持** | **既存 Undo 動作維持**（直前の全削除/削除を戻す） | 既存キーフィードバックに従う |

> **設計制約**:
> - 新しい「削除キーのフリック動作モード」切替設定は作成しない。
> - 既存の `delete_key_flick_left_preference` / `delete_key_flick_up_preference` / `delete_key_flick_down_preference` の意味・既定値（`true`）は維持する。
> - `delete_key_flick_left_preference == false` 時は左短い・左長い共に無効、`delete_key_flick_up_preference == false` 時は上短い・上長い共に無効とする。

### 3-2. しきい値算出と既存 `flick_sensitivity_preference` との関係

* 既存の `flick_sensitivity_preference`（`1..200`、既定 `100`）から `FlickGestureMath.thresholdPxForSensitivity(...)` で算出される値を **短いフリックしきい値 (`shortThresholdPx`)** としてそのまま用いる。
* 新設設定 **`delete_key_long_flick_extra_dp_preference`**（`SeekBarPreference`、範囲 `24..96` dp、既定 `48` dp）を導入し、長いフリックしきい値を次式で定義する:
  $$\text{longThresholdPx} = \text{shortThresholdPx} + \text{extraPx}$$
  ここで $\text{extraPx} = \text{extraDp} \times \text{density}$。
* これにより `flick_sensitivity_preference` が最小(`1`)〜最大(`200`)のどの値でも常に不変条件 $\text{shortThresholdPx} < \text{longThresholdPx}$ が成立する。
* 判定形状は既存の `FlickThresholdShape`（`Radial` / `Rectangular`）と回転補正 `KeyboardGeometryMath.localDelta(...)` に統一する。

### 3-3. 二段階状態遷移 (`DeleteKeyTwoStageDetector`)

* **クラス**: `com.kazumaproject.core.domain.flick.DeleteKeyTwoStageDetector`
* **段階 (`DeleteKeyFlickStage`)**:
  - `TAP` / `SHORT_LEFT` / `SHORT_UP` / `SHORT_RIGHT` / `SHORT_DOWN` / `LONG_LEFT` / `LONG_UP`
* **イベント別振る舞い**:
  1. `onDown()`: 状態を `TAP` にリセットする。
  2. `onMove(deltaX, deltaY, shortThresholdPx, longThresholdPx, thresholdShape, allowLongLeft, allowLongUp)`:
     - `FlickGestureMath.cardinalDirection(...)` と同一ロジックで基準方向 (`Left` / `Top` / `Right` / `Bottom` / `Tap`) を決める。
     - `Left` かつ `allowLongLeft == true` かつ `longThresholdPx` 到達 → `LONG_LEFT`。
     - `Top` かつ `allowLongUp == true` かつ `longThresholdPx` 到達 → `LONG_UP`。
     - `ACTION_MOVE` 中に初めて `LONG_LEFT` または `LONG_UP` に到達した瞬間の遷移のみ `enteredLongStage = true` を返し、呼び出し側で**軽い段階突入振動**を1回発火する（境界付近の連続振動を防ぐため、復帰時は `exitHysteresisPx` だけ戻ったときに内部フラグを解除し、ただし指を離す最終判定にはヒステリシスを使わない）。
     - **移動中は削除を実行しない**。指を戻して `longThresholdPx` 未満になった場合は `SHORT_*` または `TAP` に戻る。
  3. `onUp(deltaX, deltaY, ...)`:
     - 指を離した最終座標のみで最終段階を決定する（`longThresholdPx` 未満に戻っていれば `SHORT_LEFT` / `SHORT_UP` / `TAP` として解決され、全削除は発火しない）。

### 3-4. 大量テキスト分割削除・取りこぼし対策・Undo 整合性 (`FullDeleteController`)

* **クラス**: `com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.FullDeleteController`
* **定数**:
  - `DEFAULT_CHUNK_SIZE = 2000` 文字
  - `DEFAULT_MAX_CHUNKS = 50` 回（1回の全削除あたり最大 **100,000 文字**）
* **分割削除アルゴリズム（`EditorTextConnection` 抽象経由で `InputConnection` を操作）**:
  1. `beginBatchEdit()` を開始し、`finally` で必ず `endBatchEdit()` を呼ぶ。
  2. **カーソル前削除 (`DeleteDirection.BeforeCursor`)**:
     - ループ（最大 `maxChunks` 回）:
       - `getTextBeforeCursor(chunkSize)` を取得。空文字なら完了。
       - 取得長 `len = chunk.length` に対し `deleteSurroundingText(len, 0)` を実行。
       - 戻り値が `false` または削除しても `getTextBeforeCursor` が一切短くならない停滞状態を検出した場合は即中断 (`stalled = true`)。
       - 削除成功分を蓄積先頭に連結: `deletedChunks` の先頭側へ積む（例: `[oldestChunk, ..., newestChunk]` 順に結合）。
  3. **カーソル後削除 (`DeleteDirection.AfterCursor`)**:
     - `getTextAfterCursor(chunkSize)` を取得し、`deleteSurroundingText(0, len)` を実行、戻り値・停滞を監視しながら末尾側へ連結する。
  4. **Undo 履歴記録と取りこぼし時整合**:
     - 実際に削除できた文字列 `deletedText` が1文字以上ある場合のみ、`EditHistoryEntry.DeleteCommittedText(deletedText, direction)` を1エントリとして `pushEditHistoryEntry(...)` に登録する。
     - `MAX_CHUNKS` 上限到達・アプリ側 `InputConnection` 制限で途中中断した場合でも、**「実際に消えた文字群 ＝ 下フリック Undo で復元される文字群」が厳密一致**する。中断/上限到達時はユーザーへ控えめな Toast で通知する。
  5. **Undo 有効期間**:
     - 既存の `clearDeletedBuffer()` 仕様をそのまま利用し、全削除直後から次の非削除キー入力まで有効とする。
  6. **強い振動条件**:
     - 実際に削除した文字数 `deletedCharCount >= 1`（または左長フリックで実際に未確定文字列 `>= 1` 文字を消去した）場合のみ、通常キー押下振動より明確に強い振動（`VibrationEffect.createOneShot(28L, ...)` 相当）を発火する。0文字時は無振動。

### 3-5. 接続ポイントと M1 完了条件

* **接続箇所**:
  - `TenKey.kt`: `Key.SideKeyDelete` に対する `onTouchLegacy`（`IndependentKeyTouchDispatcher` も同メソッド経由）で `DeleteKeyTwoStageDetector` を呼び、長段階突入コールバックと長フリック実行コールバックを `IMEService.kt` へ通知。長段階中かつ `isLongPressed == false` の間は専用ポップアップラベル（例: `全消去` / `以降全消去`）を表示可能にする。
  - `IMEService.kt`: `keyboardView`（通常）および `keyboardViewFloating`（フローティング・分割入力）の双方を `FullDeleteController` に接続。
  - 将来の横展開備忘: `FlickKeyboardView` / `QWERTYKeyboardView` の `DeleteUntilSymbol` / `DeleteAfterCursorUntilSymbol` も同一 detector 契約で拡張可能。
* **M1 完了条件（必須テスト項目）**:
  1. **短いフリックの既存動作が変わっていないことの回帰テスト**（左短・上短・下Undo・タップ）
  2. **長いフリックの境界付近（しきい値のぎりぎり手前と奥）での判定テスト**（`longThresholdPx - 1px` / `longThresholdPx` / 突入後の指戻しキャンセル / `flick_sensitivity_preference` `1`・`100`・`200` との連動）
  3. 大量テキスト分割削除（複数チャンク結合順序、上限・停滞時の部分 Undo 完全一致、0文字無振動）の単体テスト

---

## 4. 機能 D・D2・E 仕様: かな読み日付・時刻変換と相対語彙（マイルストーン 2）

### 4-1. かな行→数字マッピング規則

* **対応表**:
  - あ行 (`あいうえお`) → `1`
  - か行 (`かきくけこがぎぐげご`) → `2`
  - さ行 (`さしすせそざじずぜぞ`) → `3`
  - た行 (`たちつてとだぢづでど`) → `4`
  - な行 (`なにぬねの`) → `5`
  - は行 (`はひふへほばびぶべぼぱぴぷぺぽ`) → `6`
  - ま行 (`まみむめも`) → `7`
  - や行 (`やゆよ`) → `8`
  - ら行 (`らりるれろ`) → `9`
  - わ行 (`わをん`) → `0`
* **除外条件**:
  - 読みに長音記号 `ー` または小書き仮名 (`ぁぃぅぇぉっゃゅょゎ`) を1文字でも含む場合は、日付・時刻候補を一切生成しない。
  - 上記マッピングに含まれない文字（英数字・記号等）を含む場合も対象外とする。

### 4-2. 日付変換（機能 D）境界仕様

* **桁数**: 2〜4桁。
* **先頭 `0` 禁止**: 月・日いずれも先頭文字が `'0'` の分割は不成立。
* **範囲**: 月 `1..12`、日 `1..maxDay(month)`。
  - `month == 2`: **うるう年判定を行わず常に `29` 日まで許容**。
  - `month in setOf(4, 6, 9, 11)`: `30` 日まで。
  - その他: `31` 日まで。
* **分割規則**:
  - 2桁: `(d0, d1)`
  - 3桁: `(d0, d1d2)` および `(d0d1, d2)` の双方を検証（例: `121` → `1/21`, `12/1`）
  - 4桁: `(d0d1, d2d3)`
* **生成フォーマット**: `"$month/$day"`, `"${month}月${day}日"`（重複除去）。

### 4-3. 時刻変換（機能 D2）境界仕様

* **桁数**: **3〜4桁のみ**（2桁では時刻候補を生成しない）。
* **先頭 `0` 許可**: 許可（例: `012` → `0:12`、 `0012` → `00:12`）。
* **分割・範囲**:
  - 3桁: `(1桁時, 2桁分)`、時 `0..23`（実範囲 `0..9`）、分 `00..59`。
  - 4桁: `(2桁時, 2桁分)`、時 `0..23`、分 `00..59`。
* **生成フォーマット**:
  - 3桁: `"${hourInt}:${minuteStr}"`, `"${hourInt}時${minuteStr}分"`（`minuteStr == "00"` のときは `"${hourInt}時"` を追加）
  - 4桁: `"${hourStr}:${minuteStr}"`, `"${hourInt}時${minuteStr}分"`（`minuteStr == "00"` のときは `"${hourInt}時"` を追加）

### 4-4. 候補順序・設定・機能 E

* 同一入力に対する表示順: **日付候補（D）を先、時刻候補（D2）を後**とし、通常変換候補群の後方に追加する。
* **機能 E（「あす」追加）**: `KanaKanjiEngine.kt` の `createTemporalDictionaryCandidates()` および `DateCandidateComposer.dailyDateInputs` に `"あす"` を追加する。
* **設定画面連携**: 既存 `DateCandidateSettingsFragment` / `AppPreference` に以下を追加する。
  - `kana_datetime_candidate_enable_preference`（既定 `true`）: かな読みからの日付・時刻候補生成 ON/OFF
  - `temporal_word_candidate_enable_preference`（既定 `true`）: 今日・明日・あす・今などの候補 ON/OFF

---

## 5. 機能 F 仕様: タッチ位置オフセット補正（マイルストーン 3）

* **対象設定キー**:
  - `touch_offset_x_dp_preference`（`Int`、範囲 `-12..12` dp、既定 `0`）
  - `touch_offset_y_dp_preference`（`Int`、範囲 `-12..12` dp、既定 `0`）
* **適用箇所**:
  - `TenKey.pressedKeyByMotionEvent` → `TenKeyHitTest.resolveKey(adjustedX, adjustedY, ...)` の呼び出し前段（`ACTION_DOWN` / `ACTION_POINTER_DOWN` のキーヒット判定座標のみ）。
  - `FlickKeyboardView` のキーヒット判定にも同じ補正ロジックを適用可能とする。
* **安全要件**:
  - 補正後座標 `(x + offsetXPx, y + offsetYPx)` はビューの有効矩形 `[0f, (width - 1).toFloat()]` / `[0f, (height - 1).toFloat()]` 内にクランプし、端キーが押せなくなる問題を防止する。
  - **フリック変位判定 `(currentX - initialX, currentY - initialY)` にはオフセットを混入しない**（感度・方向判定への影響をゼロにする）。

---

## 6. テスト戦略・検証方法

1. **Pure Kotlin ユニットテスト（`JUnit 4`）**:
   - `core`: `DeleteKeyTwoStageDetectorTest`, `KanaReadingDateTimeConverterTest`（予定）
   - `app`: `FullDeleteControllerTest`（フェイク `EditorTextConnection` 使用）
   - `tenkey`: `TenKeyHitTestTest` 拡張（オフセット境界＋端クランプ）
2. **ローカル実機/エミュレータ確認コマンド**:
   ```bash
   ./gradlew :core:testDebugUnitTest :tenkey:testDebugUnitTest :app:testLiteStandardDebugUnitTest
   ./gradlew :app:assembleLiteStandardDebug :app:lintLiteStandardDebug
   ./gradlew :app:installLiteStandardDebug
   ```
