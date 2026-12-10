# DB設計書

## 1. 目的と範囲

やること管理アプリが使用するデータベースの構造を定める。データベースはMySQLとし、テーブルは `todos` の1つだけとする。

画面の配置や画面間の移動は、本書では定めず、別途作成する画面設計書で定める。

## 2. テーブル一覧

| テーブル名 | 内容 | 行の単位 |
|---|---|---|
| `todos` | 登録したやることを保存する | やること1件につき1行 |

## 3. `todos` テーブル定義

| カラム名 | データ型 | NULL | 初期値・自動設定 | 説明 |
|---|---|---|---|---|
| `id` | `BIGINT` | 不可 | 自動採番 | 1件を識別する番号。主キー（行を一意に識別する列） |
| `title` | `VARCHAR(255)` | 不可 | なし | やること。最大255文字 |
| `detail` | `VARCHAR(255)` | 可 | なし | メモ。最大255文字 |
| `category` | `VARCHAR(255)` | 不可 | なし | ジャンル |
| `priority` | `INT` | 不可 | `2` | 優先度。`1`＝高、`2`＝中、`3`＝低 |
| `due_date` | `DATE` | 可 | なし | 期限 |
| `completed` | `BOOLEAN` | 不可 | `FALSE` | 完了状態。`FALSE`＝未完了、`TRUE`＝完了 |
| `created_at` | `DATETIME` | 不可 | MySQLが現在日時を設定 | 登録日時 |
| `updated_at` | `DATETIME` | 不可 | MySQLが登録時・更新時に設定 | 最終更新日時 |

## 4. テーブル作成SQL（DDL）

DDL（データベースにテーブルを作るSQL）は次のとおり。

```sql
CREATE TABLE todos (
    id BIGINT NOT NULL AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    detail VARCHAR(255) NULL,
    category VARCHAR(255) NOT NULL,
    priority INT NOT NULL DEFAULT 2,
    due_date DATE NULL,
    completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) DEFAULT CHARACTER SET utf8mb4;
```

## 5. 要件とカラムの対応

| カラム | 対応する要件 | 対応内容 |
|---|---|---|
| `id` | 要件定義書 3.3、3.4、3.6、6／仕様案 2、5-2、5-5 | 編集・削除する対象の特定、存在しない番号の判定、操作記録で対象番号を残す |
| `title` | 要件定義書 3.1、3.2、3.4、3.5、4、6／仕様案 2、4、5-1、5-4、5-5 | やることの表示・登録・編集・削除確認、部分一致検索。必須で255文字以内。操作記録には内容を含めない |
| `detail` | 要件定義書 3.2、3.3、4、6／仕様案 2、4、5-1、5-5 | 任意のメモ。255文字以内。操作記録には内容を含めない |
| `category` | 要件定義書 3.1、3.2、3.3、3.4、3.5、4／仕様案 2、4、5-1、5-4 | ジャンルの表示・登録・編集・削除確認、完全一致検索。必須で、決められた5種類から選択する |
| `priority` | 要件定義書 3.1、3.2、3.3、4／仕様案 2、4、5-1 | 優先度の登録・編集と表示。必須で、値は `1`・`2`・`3`。初期値は `2` |
| `due_date` | 要件定義書 3.1、3.2、3.3、3.4、3.5／仕様案 2、4、5-4 | 任意の期限。表示、期限順の並び替え、削除確認に使用する |
| `completed` | 要件定義書 3.1、3.3／仕様案 2、4 | 完了・未完了の状態を保存し、編集・表示する。初期値は未完了 |
| `created_at` | 仕様案 2 | 登録日時をMySQLが自動設定する |
| `updated_at` | 仕様案 2 | 登録時と更新時にMySQLが日時を自動設定する |

## 6. 値と保存の決まり

- `id` は登録時にMySQLが自動で採番する。
- `title`、`category`、`priority`、`completed`、`created_at`、`updated_at` は必ず値を持つ。
- `detail` と `due_date` は値がなくても保存できる。
- `priority` の初期値は `2`（中）、`completed` の初期値は `FALSE`（未完了）とする。
- ジャンルとして選べる値は「デザイン」「マーケティング」「プログラミング」「資格」「就職活動」とする。
- `created_at` は作成時に現在日時を設定し、`updated_at` は作成時と更新時に現在日時へ設定する。

## 7. 仕様案に明記されていない点

- DDLでは日本語の保存に対応するため、文字コードに `utf8mb4` を指定した。これはデータ型・文字数などの仕様案の項目に明記されていない補足設定である。
- ジャンルの候補と優先度の値は仕様案に定義されているが、DB側で候補外の値を拒否する制約は指定されていない。そのため、このDDLには `CHECK` 制約を追加していない。
- 期限が空の行を期限順に並べる位置や、期限が同じ行どうしの順番は資料に指定がないため、本書では決めていない。
- 検索や並び替え用の追加インデックス（検索を速くするための仕組み）は資料に指定がないため、本書では追加していない。

## 8. 参照資料

- `requirements.md`
- `仕様書handout_app_spec.md`（作業フォルダ内の仕様案。指定された `handout_app_spec.md` という名前のファイルは見つからなかったため、このファイルを参照）
