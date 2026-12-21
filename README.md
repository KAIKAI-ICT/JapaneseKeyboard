# Sumire（スミレ）— 完全オフラインの日本語 IME

**Sumire（スミレ）** は、`INTERNET` 権限を持たず端末内で完結する、プライバシー重視の Android 用日本語・英語キーボード（`InputMethodService`）です。  
**Kotlin / Jetpack Compose / Material 3 / Room / DataStore** で単一モジュール（`:app`）構成に再構築しています。

> バージョン: `0.2.0` (`versionCode = 2`) / 最小対応 Android: API 24（Android 7.0）

---

## プライバシーとセキュリティの保護設計

- **ネットワーク権限ゼロ**: `AndroidManifest.xml` が宣言する権限は `android.permission.VIBRATE` のみです。解析・広告・外部通信 SDK は含みません。
- **バックアップ・移行からの除外**: `android:allowBackup="false"` に加え、`res/xml/data_extraction_rules.xml` により `cloud-backup` と `device-transfer` の双方からデータベース（Room）とクリップボード履歴ファイルを除外しています。
- **安全側の初期設定**: クリップボード履歴の自動保存は初期値 **OFF（オプトイン）** です。有効時でも `EXTRA_IS_SENSITIVE` 付きクリップや保護入力欄の内容は取り込みません。
- **パスワード欄・非学習欄の自動保護**: パスワード入力欄（4種）および `EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING` が指定された入力欄では、学習・バイグラム予測・次単語予測・Undo バッファ保持・クリップボード自動保存を自動停止し、ツールバーに `保護` / `非学習` バッジを表示します。
- **機密定型文の暗号化保存と書き出し保護**: パスワード・PIN 等の機密カテゴリ定型文は端末内 **Android Keystore（AES-256-GCM）** で暗号化して Room に保存します（既存平文レコードは起動時に自動移行）。通常の平文 JSON エクスポート時は機密項目を自動除外し、パスワードも含めて移行したい場合はパスフレーズ保護の **暗号化エクスポート（PBKDF2WithHmacSHA256 + AES-256-GCM）** を選択できます。

詳細は [`SECURITY.md`](SECURITY.md) を参照してください。

---

## 主な機能

- **実 IME とアプリ内サンドボックスの共通 UI**: システムの `IMEService` とアプリ内テスト画面（`StudioHomeScreen`）で同じ Compose キーボード（`SumireKeyboardPanel`）を共有します。
- **多彩な入力モード**
  - **12キー フリック / 花びら入力 / トグル＋フリック（`かな`）**: 5方向フリック、放射状の花びら入力、゛゜小変換、変換確定前のカタカナ切替（全角/半角選択可）。
  - **QWERTY ローマ字（`ローマ`） / 英語（`ABC`）**: 数字行・2ページ記号レイヤー・英単語スペル補正。
  - **50音グリッド（`50音`）** / **カスタム FreeFlick（`カスタム`）**: 5方向をキー単位で自由編集。
- **純粋 Kotlin オフライン変換エンジン**
  - 同梱の Mozc LOUDS 辞書（`assets/system/*.dat.zip`）・品詞テーブル・接続行列・Segmenter・N-gram スコアを用いた N-best Viterbi ビーム探索。
  - 予測変換・次単語予測（Zero-Query / 学習バイグラム）・氏名分割学習を組み合わせたフルネーム候補生成・数詞/助数詞表記・日時/元号・かな読み日時変換・計算式/数式（`[文字]` / `[TeX]`）・絵文字/顔文字/記号/ことわざ辞書。
  - 候補欄の 1段/2段切替、下フリック展開、右スワイプ末尾ジャンプ・左フリック先頭戻り。
- **付属スタジオ画面**
  - **スタジオ**: リアルタイム入力・変換サンドボックス、IME 有効化/切替ショートカット。
  - **辞書ハブ**: ユーザー辞書・定型文（ジャンルタブ・最近使った順タブ・機密マスク既定切替）・候補順序上書き・学習語管理。
  - **カスタム配列**: FreeFlick レイアウトのビジュアル編集。
  - **クリップボード履歴**: ピン留め・検索・編集・削除確認・JSON 入出力。
  - **設定**: 5種のテーマプリセット＋3色カスタムテーマ、キー高・フリック感度・タッチ位置オフセット・片手モード・フルバックアップ入出力。

---

## 変換性能・精度の実測値（JVM ベンチマーク）

同梱の本番辞書バイナリ（`system/*.dat.zip`, `pos_table.dat`, `connectionId.dat.zip`, `ngram/*`, `mozc/segmenter.dat`, `mozc/node_attribute_by_lid.dat`）をそのまま読み込む `ConversionBenchmarkTest` を実行した実測値です。

| 項目 | 実測値 |
| --- | --- |
| 辞書コールドロード時間 | **428.5 ms**（品詞 3.0 / 接続行列 86.1 / システム辞書 296.0 / N-gram+Segmenter 43.4 ms） |
| 評価ケース数 | **30 件**（一般語・カタカナ語・複文節フレーズ） |
| 変換レイテンシ | 平均 **7.47 ms** / p50 **6.74 ms** / p95 **17.45 ms** / 最大 **22.17 ms** |
| 変換精度（学習なし素の辞書） | Top-1 **28/30 (93.3%)** / Top-5 **30/30 (100.0%)** |
| ユニットテスト | **161 件成功**（失敗 0・エラー 0・スキップ 0） |
| Debug APK サイズ | **約 78.1 MiB**（81,923,202 bytes、未圧縮辞書アセット含む） |

> ※ 上記は開発環境 JVM 上での `ConversionBenchmarkTest` 実測値であり、Android 実機上の起動時間・メモリ・バッテリー・体感遅延や、学習適用後・他社 IME との大規模コーパス比較とは異なります。

---

## ビルド・テスト手順

リポジトリルートで以下を実行します。

```bash
# Debug APK のビルド（app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug --no-daemon

# 全ユニットテストの実行（161件）
./gradlew :app:testDebugUnitTest --no-daemon

# 変換ベンチマーク単体の実行
./gradlew :app:testDebugUnitTest --tests "*.ConversionBenchmarkTest" --info --no-daemon

# 未署名の Release APK ビルド（配布時は別途ご自身の鍵で署名してください）
./gradlew :app:assembleRelease --no-daemon
```

### Android 端末への導入方法（開発版）
1. `./gradlew :app:assembleDebug --no-daemon` で `app/build/outputs/apk/debug/app-debug.apk` を生成します。
2. APK を端末へ転送してインストールします。
3. **設定 → システム → キーボード（言語と入力） → 画面キーボード** で「スミレ」を有効化し、入力方法として選択します。

---

## アーキテクチャと上流プロジェクトについて

- 本アプリは `:app` 単一モジュール（Jetpack Compose + 純粋 Kotlin 変換エンジン）です。設計と拡張ルールは [`ARCHITECTURE.md`](ARCHITECTURE.md) を参照してください。
- 上流のネイティブ C++/JNI ライブラリ（`louds_native.cpp`、GGUF 推論、Vulkan reranker）や外部 Mushroom AIDL 連携は、NDK 依存を避けオフライン保守性を高めるため含めていません（`ConverterNativeBridge` は常に利用不可を返し、全変換が純粋 Kotlin 経路で動作します）。
- **上流クレジット**: 本プロジェクトは [KazumaProject/JapaneseKeyboard](https://github.com/KazumaProject/JapaneseKeyboard) を出発点に再構築した派生プロジェクトです。同梱辞書および第三者ライブラリのライセンスは [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md) にまとめています。
- `.github/workflows/` には `:app` ビルド・テスト用の `ci.yml` と、上流リリースの通知確認用 `watch-upstream-releases.yml` を配置しています（上流とは構造が異なるため `git merge` による自動統合は禁止です）。

---

## English Overview

Sumire is a 100% offline Japanese & English Android IME rewritten in Kotlin, Jetpack Compose, Material 3, Room, and DataStore (`:app` single module). It declares only `android.permission.VIBRATE` (no `INTERNET` permission), disables backups and excludes DB/clipboard from device transfers, defaults automatic clipboard capture to **off**, automatically pauses learning/prediction/undo buffering/clipboard capture in password and `IME_FLAG_NO_PERSONALIZED_LEARNING` editors, encrypts sensitive templates at rest with Android Keystore AES-256-GCM, and excludes sensitive templates from plaintext JSON exports.
