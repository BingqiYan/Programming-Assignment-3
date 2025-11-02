# build.ps1 - single-quoted here-string; variables won't expand during write
Remove-Item -Recurse -Force .\out -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Path .\out -Force | Out-Null

# collect .java under src\main\java
$src = Get-ChildItem -Recurse -Path .\src\main\java -Filter *.java | ForEach-Object { $_.FullName }

if ($null -eq $src -or $src.Count -eq 0) {
    Write-Host 'No .java files found under src\main\java'
    exit 1
}

# compile
& javac -encoding UTF-8 -d out $src
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host 'Compile OK'
