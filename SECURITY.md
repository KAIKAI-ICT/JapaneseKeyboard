# セキュリティポリシー / プライバシーポリシー (Sumire / スミレ)

Sumire（スミレ）は、ネットワーク権限を持たない**完全オフライン動作の日本語 IME**です。入力内容・変換履歴・辞書・クリップボード履歴・定型文を外部サーバーへ送信することはありません。

---

## サポート対象バージョン

最新のリリース / ビルドを対象にセキュリティ修正を行います。

| Version | Supported |
| --- | --- |
| Latest (`0.2.x`) | ✅ |
| Older | ❌ |

---

## プライバシー・セキュリティ設計

1. **ネットワーク権限ゼロ**
   - `app/src/main/AndroidManifest.xml` で宣言している権限は `android.permission.VIBRATE` のみです。
   - `INTERNET` 権限を持たず、Google Play Services 等のサードパーティ解析・広告・クラッシュ送信 SDK は一切含みません。
   - Cookie の使用や外部へのログ送信も行いません。

2. **端末バックアップ・移行からの除外**
   - `android:allowBackup="false"` を設定しています。
   - `res/xml/data_extraction_rules.xml` により、`cloud-backup` および `device-transfer` の双方からデータベース（Room）とクリップボード履歴ファイル（`clipboard_history/`）を除外しています。

3. **安全側の初期設定と入力保護**
   - クリップボード履歴の自動保存は初期値 **OFF（オプトイン）** です。
   - `EXTRA_IS_SENSITIVE` フラグ付きのクリップボード項目は取り込み対象から除外します。
   - パスワード入力欄（`TYPE_TEXT_VARIATION_PASSWORD` / `VISIBLE_PASSWORD` / `WEB_PASSWORD` / `TYPE_NUMBER_VARIATION_PASSWORD`）および `EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING` が指定された入力欄では、以下を自動的に一時停止します。
     - 変換学習・バイグラム学習・次単語予測
     - Undo 用直前確定バッファ保持
     - クリップボード自動取り込み
     - ツールバーに `保護`（パスワード欄）または `非学習`（シークレット入力欄）バッジを表示します。

4. **機密定型文の保存・書き出し保護**
   - パスワード・PIN 等の機密カテゴリ定型文は、端末内 **Android Keystore（AES-256-GCM / ランダム IV / 認証タグ 128bit）** で暗号化して Room に保存します（既存の平文レコードも起動時に暗号化移行されます）。
   - 定型文単体およびフルバックアップの平文 JSON エクスポート時は、機密カテゴリ定型文を自動的に除外し、除外件数をユーザーへ通知します。

5. **完全オフラインのデータ管理**
   - 変換・予測・学習・ユーザー辞書・カスタム配列・クリップボード履歴・定型文はすべて端末内で完結します。
   - アプリのストレージ消去またはアンインストールで、端末内データを完全に削除できます。

---

## 脆弱性の報告

セキュリティ上の問題を発見した場合は、公開 Issue に再現手順や秘密情報を含めず、リポジトリのプライベートなセキュリティ報告（GitHub Security Advisories 等）またはメンテナーへの非公開連絡手段でご報告ください。

---

## 上流プロジェクトとの関係

Sumire は [KazumaProject/JapaneseKeyboard](https://github.com/KazumaProject/JapaneseKeyboard) を出発点に、単一モジュール `:app`・Jetpack Compose・純粋 Kotlin 変換エンジンへ再構築した派生プロジェクトです。同梱辞書・オープンソースライセンスの詳細は [`THIRD-PARTY-NOTICES.md`](THIRD-PARTY-NOTICES.md) を参照してください。

---

## English Summary

Sumire is a fully offline Japanese IME for Android. It declares only `android.permission.VIBRATE` (no `INTERNET` permission), bundles no analytics, ads, or Google Play Services SDKs, sets `allowBackup="false"`, excludes databases and clipboard history from both cloud backups and device-to-device transfers, keeps automatic clipboard capture **off by default**, pauses learning/prediction/undo buffering/clipboard capture on password fields and `IME_FLAG_NO_PERSONALIZED_LEARNING` editors, encrypts sensitive templates at rest using Android Keystore AES-256-GCM, and automatically excludes sensitive templates from plaintext JSON exports.
