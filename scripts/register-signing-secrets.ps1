<#
.SYNOPSIS
    リリース署名情報を、リポジトリ外の暗号化ファイルへ登録する。

.DESCRIPTION
    local.properties に RELEASE_* の 4 項目があればそれを取り込み、無ければ入力を求める。
    値は SecureString として Export-Clixml で保存する（Windows の DPAPI により、同じ PC の同じ
    ユーザーだけが復号できる）。値は画面へ表示しない。local.properties は変更しない。
    PC の再セットアップでは復号できなくなるため、原本はパスワードマネージャーにも保管する。
    RELEASE_STORE_FILE は、実在する鍵ストアの絶対パスである必要がある。

.PARAMETER SecretsFile
    保存先。省略時は %USERPROFILE%\.secrets\android\romcha.xml。

.PARAMETER PropertiesFile
    取り込み元の properties ファイル。省略時はリポジトリのルートの local.properties。

.PARAMETER Force
    既存の署名情報ファイルを上書きする。

.EXAMPLE
    pwsh -NoProfile -File scripts\register-signing-secrets.ps1
#>
param(
    [string]$SecretsFile = (Join-Path $env:USERPROFILE ".secrets\android\romcha.xml"),
    [string]$PropertiesFile = (Join-Path (Split-Path -Parent $PSScriptRoot) "local.properties"),
    [switch]$Force
)

$ErrorActionPreference = "Stop"

if ((Test-Path -LiteralPath $SecretsFile) -and -not $Force) {
    throw "既に登録されています（上書きは -Force）: $SecretsFile"
}

$names = "RELEASE_STORE_FILE", "RELEASE_STORE_PASSWORD", "RELEASE_KEY_ALIAS", "RELEASE_KEY_PASSWORD"
$found = @{}
if (Test-Path -LiteralPath $PropertiesFile) {
    # Windows PowerShell 5.1 でも動くよう、Latin-1 は .NET で指定して読む。
    $path = (Resolve-Path -LiteralPath $PropertiesFile).ProviderPath
    foreach ($line in [System.IO.File]::ReadAllLines($path, [System.Text.Encoding]::GetEncoding(28591))) {
        if ($line -match "^\s*(RELEASE_[A-Z_]+)\s*[=:]\s*(.*)$") {
            $name = $Matches[1]
            $raw = $Matches[2]
            # 円記号の組（\\）を先に除き、大文字小文字を区別して単独のエスケープだけを拒否する。
            if (($raw -replace "\\\\", "") -cmatch "\\[utnrf]") {
                throw "${name} に未対応のエスケープがあります。パスの区切りは / か \\ にしてください。パスワードの場合は local.properties を退避して手入力してください。"
            }
            # Java Properties のエスケープ（\: \= \\ など）を戻す。
            $found[$name] = $raw -replace "\\(.)", '$1'
        }
    }
}

$secrets = @{}
foreach ($name in $names) {
    if ($found[$name]) {
        $secrets[$name] = ConvertTo-SecureString $found[$name] -AsPlainText -Force
    } else {
        $secrets[$name] = Read-Host -Prompt $name -AsSecureString
    }
    if ($secrets[$name].Length -eq 0) { throw "${name} が空です。" }
}

# 相対パスのまま登録すると鍵ストアの移動後に署名できなくなるため、登録前に確認する。
$storeFile = [System.Net.NetworkCredential]::new("", $secrets["RELEASE_STORE_FILE"]).Password
if (-not ([System.IO.Path]::IsPathRooted($storeFile) -and (Test-Path -LiteralPath $storeFile -PathType Leaf))) {
    throw "RELEASE_STORE_FILE は、実在する鍵ストアの絶対パスにしてください。"
}

New-Item -ItemType Directory -Force (Split-Path -Parent $SecretsFile) | Out-Null
$secrets | Export-Clixml -LiteralPath $SecretsFile

Write-Host "登録しました: $SecretsFile"
