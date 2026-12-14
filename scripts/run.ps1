param(
    [Parameter(Mandatory = $true)]
    [string]$Prompt,
    [ValidateSet("mock", "ollama")]
    [string]$Mode = "mock",
    [string]$Model = "qwen2.5:7b",
    [int]$Port = 8001,
    [string]$DbPath = "",
    [switch]$ShowPrompt
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Py = Join-Path $Root ".venv\Scripts\python.exe"
$Srv = Join-Path $Root "llm-service\server.py"
$env:JAVA_HOME = "C:\Users\Vladut\.jdks\jbr-21.0.11"
$Mvn = "C:\Users\Vladut\.m2\wrapper\dists\apache-maven-3.9.11-bin\6mqf5t809d9geo83kj4ttckcbc\apache-maven-3.9.11\bin\mvn.cmd"

$Proc = Start-Process -FilePath $Py -ArgumentList @($Srv, "--port", "$Port", "--mode", $Mode, "--model", $Model) -WorkingDirectory $Root -PassThru -NoNewWindow
try {
    $Ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        try {
            if ((Invoke-RestMethod "http://127.0.0.1:$Port/health" -TimeoutSec 5).status -eq "ok") {
                $Ready = $true
                break
            }
        } catch { Start-Sleep -Milliseconds 300 }
    }
    if (-not $Ready) {
        throw "LLM sidecar ($Mode) did not become ready at http://127.0.0.1:$Port/health (check if Ollama is running)."
    }

    $env:MUSIC_PROMPT = $Prompt
    $ExecArgs = "--llm-url http://127.0.0.1:$Port"
    if ($DbPath -ne "") { $ExecArgs += " --db $DbPath" }
    if ($ShowPrompt) { $ExecArgs += " --show-prompt" }
    Push-Location $Root
    try {
        & $Mvn -o -q -f (Join-Path $Root "pom.xml") compile exec:java "-Dexec.args=$ExecArgs"
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    } finally { Pop-Location }
} finally {
    if ($Proc -and -not $Proc.HasExited) { Stop-Process -Id $Proc.Id -Force -ErrorAction SilentlyContinue }
}
