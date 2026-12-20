<#
.SYNOPSIS
Runs the calibration of game-flow 2.5 (ADR 0107) from the calibration bundle.

.DESCRIPTION
Steps: decks (the decks' round-robin, played once), tune (the Characters moved along the Ladder into
their bands), final (the Characters' round-robin at the tuned Budgets, with the decks of step 1), install
(the Budgets into roster\character, calibration.json into roster). Each step keeps its output in the run
directory and is skipped when it is there, so a stopped run goes on where it was (the tuning from its
checkpoint). A run\decks.json is checked first and played again when the cards, the decks or the game's
code changed (ADR 0175), so one put back from an earlier run is reused when it can be.
-From more goes on with a finished tuning from its checkpoint for -Rounds more rounds, then plays the
final and installs again.

Bring back the roster folder and the run folder: they hold the tuned Character files, any decks you
edited, calibration.json and the logs.

.EXAMPLE
.\calibrate.cmd
.\calibrate.cmd -From tune -Final 100
.\calibrate.cmd -From more -Rounds 6
.\calibrate.cmd -Run bench 16 7 run\decks.json roster\deck\nr-control.json
#>
[CmdletBinding(PositionalBinding = $false)]
param(
    # the run directory, beside this script unless absolute
    [string]$Out = "run",
    # start again from decks, tune or final, dropping that step's output and the later ones; more: go on
    # with a finished tuning for -Rounds more rounds, then final and install again
    [ValidateSet("", "decks", "tune", "final", "more")][string]$From = "",
    # games per pair of the decks' round-robin, the final's too
    [int]$Decks = 40,
    # games per pair while tuning
    [int]$Tune = 12,
    # tuning rounds at most
    [int]$Rounds = 10,
    # games per pair of the final Characters' round-robin
    [int]$Final = 40,
    # the tuning's seed; the final run plays Seed + 1
    [long]$Seed = 1,
    # keep the results in the run directory only
    [switch]$NoInstall,
    # run one calibration command instead (decks, bench, probe, ladder, tune, measure, all, apply)
    [switch]$Run,
    [Parameter(ValueFromRemainingArguments = $true)][string[]]$Rest
)
$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

# the bundle's runtime, else JAVA_HOME's, else the one on the PATH (a JDK 25)
$candidates = @((Join-Path $root "runtime\bin\java.exe"), (Join-Path $root "runtime/bin/java"))
if ($env:JAVA_HOME) { $candidates += @((Join-Path $env:JAVA_HOME "bin\java.exe"), (Join-Path $env:JAVA_HOME "bin/java")) }
$java = ($candidates | Where-Object { Test-Path $_ -PathType Leaf } | Select-Object -First 1)
if (-not $java) { $java = "java" }
$data = if ($env:TAVERN_DATA) { $env:TAVERN_DATA } else { Join-Path $root "data.json" }
if (-not (Test-Path $data)) { throw "no $data`: put the dump there or set TAVERN_DATA" }

$log = $null

function Calibrate {
    $classpath = (Get-ChildItem (Join-Path $root "lib") -Filter *.jar | ForEach-Object FullName) -join [IO.Path]::PathSeparator
    $command = @("-Dtavern.data=$data", "-Dtavern.roster=$(Join-Path $root 'roster')", "-cp", $classpath,
        "io.github.digitalsmile.tavern.sim.calibrate.CalibrationMain") + $args
    if ($log) { & $java @command | ForEach-Object { $_; Add-Content -Path $log -Value $_ } } else { & $java @command }
    if ($LASTEXITCODE -ne 0) { throw "calibration command '$($args -join ' ')' failed ($LASTEXITCODE)" }
}

if (-not [System.IO.Path]::IsPathRooted($Out)) { $Out = Join-Path $root $Out }
New-Item -ItemType Directory -Force $Out | Out-Null

if ($Run) {
    $log = Join-Path $Out "commands.log"
    Add-Content -Path $log -Value @("", "== $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') $($Rest -join ' ')")
    Push-Location $root
    try { Calibrate @Rest } finally { Pop-Location }
    exit 0
}
$decksFile = Join-Path $Out "decks.json"
$tuneFile = Join-Path $Out "tune.json"
$tuneDone = Join-Path $Out "tune.done"
$finalFile = Join-Path $Out "calibration.json"
$drop = switch ($From) {
    "decks" { @($decksFile, $tuneFile, "$tuneFile.checkpoint", $tuneDone, $finalFile) }
    "tune" { @($tuneFile, "$tuneFile.checkpoint", $tuneDone, $finalFile) }
    "final" { @($finalFile) }
    "more" { @($tuneDone, $finalFile) }
    default { @() }
}
$drop | Where-Object { Test-Path $_ } | Remove-Item

$log = Join-Path $Out "calibrate.log"
function Say([string[]]$lines) {
    $lines | ForEach-Object { Write-Host $_ }
    Add-Content -Path $log -Value $lines
}
function Step($text) {
    Say @("", "== $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') $text")
}
function Count($pairs, $games) { "{0:N0} pairs x $games = {1:N0} games" -f $pairs, ($pairs * $games) }

$deckCount = @((Get-Content -Raw (Join-Path $root "roster\deck\pool.json") | ConvertFrom-Json).decks).Count
$characterCount = @((Get-Content -Raw (Join-Path $root "roster\character\roster.json") | ConvertFrom-Json).characters).Count
$deckPairs = $deckCount * ($deckCount - 1) / 2
$characterPairs = $characterCount * ($characterCount - 1) / 2
$version = Join-Path $root "version.txt"
$memory = try { "{0:N0} GB of memory" -f ((Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory / 1GB) } catch { "memory unknown" }
Step "calibration run"
Say @(
    "  bundle:     $(if (Test-Path $version) { (Get-Content $version) -join '; ' } else { 'no version.txt' })",
    "  machine:    $([Environment]::ProcessorCount) cores, $memory, $([Environment]::OSVersion.VersionString)",
    "  java:       $java",
    "  cards:      $data",
    "  roster:     $(Join-Path $root 'roster') ($deckCount decks, $characterCount Characters)",
    "  run:        $Out",
    "  parameters: -Decks $Decks -Tune $Tune -Rounds $Rounds -Final $Final -Seed $Seed$(if ($From) { " -From $From" })$(if ($NoInstall) { ' -NoInstall' })",
    "  1 decks:    the neutral Profile on every deck, $(Count $deckPairs $Decks), seed $Seed -> run\decks.json$(if (Test-Path $decksFile) { ' (there: reused unless the cards, decks or code changed)' })",
    "  2 tune:     the Characters into their bands, up to $(Count $characterPairs $Tune) a round (later rounds replay only the moved Characters' pairs), at most $Rounds rounds, seed $Seed -> run\tune.json$(if (Test-Path $tuneDone) { ' (done, skipped)' } elseif ($From -eq 'more') { " (goes on from its checkpoint for $Rounds more rounds)" } elseif (Test-Path "$tuneFile.checkpoint") { ' (resumes from its checkpoint)' })",
    "  3 final:    the Characters at the tuned Budgets, $(Count $characterPairs $Final), seed $($Seed + 1), and the decks of run\decks.json -> run\calibration.json$(if (Test-Path $finalFile) { ' (done, skipped)' })",
    "  4 install:  $(if ($NoInstall) { 'skipped (-NoInstall)' } else { 'the tuned Budgets into roster\character, calibration.json into roster' })")

if (Test-Path $decksFile) {
    Step "1 decks: checking run\decks.json against these cards, decks and code"
    $current = $true
    try { Calibrate check-decks $decksFile } catch { $current = $false }
    if (-not $current) {
        Say "  played again; the steps after it are dropped too (run\decks.json kept as run\decks.json.stale)"
        Move-Item -Force $decksFile "$decksFile.stale"
        @($tuneFile, "$tuneFile.checkpoint", $tuneDone, $finalFile) | Where-Object { Test-Path $_ } | Remove-Item
    }
}

if (-not (Test-Path $decksFile)) {
    Step "1 decks: $(Count $deckPairs $Decks), seed $Seed"
    Calibrate decks $Decks $Seed "$decksFile.partial"
    Move-Item -Force "$decksFile.partial" $decksFile
}

if (-not (Test-Path $tuneDone)) {
    if ($From -eq "more") {
        if (-not (Test-Path "$tuneFile.checkpoint")) { throw "-From more needs run\tune.json.checkpoint" }
        Step "2 tune: continued from its checkpoint for at most $Rounds more rounds, $Tune games a pair, seed $Seed"
        Calibrate tune $Tune $Seed $Rounds $tuneFile more
    } elseif (Test-Path "$tuneFile.checkpoint") {
        Step "2 tune: resumed from its checkpoint, $Tune games a pair, at most $Rounds rounds, seed $Seed"
        Calibrate tune $Tune $Seed $Rounds $tuneFile resume
    } else {
        Step "2 tune: $Tune games a pair, at most $Rounds rounds, seed $Seed, starting from the decks' strengths in run\decks.json"
        Calibrate tune $Tune $Seed $Rounds $tuneFile $decksFile
    }
    New-Item -ItemType File -Force $tuneDone | Out-Null
}

if (-not (Test-Path $finalFile)) {
    Step "3 final: the Characters at run\tune.json's Budgets, $(Count $characterPairs $Final), seed $($Seed + 1); the decks of run\decks.json"
    Calibrate all $Final $Decks ($Seed + 1) "$finalFile.partial" $tuneFile $decksFile
    Move-Item -Force "$finalFile.partial" $finalFile
}

if (-not $NoInstall) {
    Step "4 install: the Budgets of run\tune.json into roster\character, run\calibration.json into roster"
    Calibrate apply $tuneFile
    Copy-Item -Force $finalFile (Join-Path $root "roster\calibration.json")
}

Step "done; bring back the roster and run folders (zip them)"
