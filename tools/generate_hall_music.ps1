$ErrorActionPreference = "Stop"

$ffmpeg = "C:\ffmpeg\bin\ffmpeg.exe"
if (-not (Test-Path -LiteralPath $ffmpeg)) {
    throw "FFmpeg was not found at $ffmpeg"
}

$duration = 84
$output = Join-Path $PSScriptRoot "..\src\main\resources\assets\relicsofthefallen\sounds\music\fallen_king_hall.ogg"

# A fully original, procedurally synthesised dark-regal ambient piece. Keeping the
# source here makes the shipped OGG reproducible without copyrighted source audio.
# The low register arrives in short swells instead of vibrating continuously.
$drone = "0.032*sin(2*PI*110*t)*(0.58+0.42*sin(2*PI*0.019*t))+0.023*sin(2*PI*146.832*t+0.2*sin(2*PI*0.027*t))+0.013*sin(2*PI*220*t)*(0.45+0.55*sin(2*PI*0.013*t))"
$bassSwell = "0.045*between(mod(t\,28)\,0\,10)*pow(sin(PI*mod(t\,28)/10)\,2)*sin(2*PI*55*t)+0.022*between(mod(t\,28)\,2\,12)*pow(sin(PI*(mod(t\,28)-2)/10)\,2)*sin(2*PI*73.416*t)"
$motif = "0.035*between(mod(t\,21)\,2\,8)*pow(sin(PI*(mod(t\,21)-2)/6)\,2)*sin(2*PI*293.665*t)+0.028*between(mod(t\,21)\,8\,14)*pow(sin(PI*(mod(t\,21)-8)/6)\,2)*sin(2*PI*349.228*t)+0.025*between(mod(t\,21)\,14\,20)*pow(sin(PI*(mod(t\,21)-14)/6)\,2)*sin(2*PI*220*t)"

$filter = @"
[0:a]highpass=f=82,lowpass=f=620,volume=0.76[drone];
[1:a]highpass=f=75,lowpass=f=1050,volume=0.70[air];
[2:a]highpass=f=48,lowpass=f=185,volume=0.48[bass];
[3:a]highpass=f=120,lowpass=f=1500,volume=0.70[motif];
[drone][air][bass][motif]amix=inputs=4:duration=longest:normalize=0,highpass=f=48,acompressor=threshold=0.125:ratio=2.2:attack=55:release=900:makeup=1.15,asplit=2[left-source][right-source];
[left-source]aecho=0.82:0.50:190|470:0.18|0.09[left];
[right-source]adelay=35,aecho=0.82:0.48:270|610:0.16|0.08[right];
[left][right]join=inputs=2:channel_layout=stereo,atrim=start=0:end=$duration,afade=t=in:st=0:d=3,afade=t=out:st=81:d=3,loudnorm=I=-20:TP=-2:LRA=9,aresample=44100[out]
"@ -replace "`r?`n", ""

$arguments = @(
    "-hide_banner", "-loglevel", "warning", "-y",
    "-f", "lavfi", "-i", "aevalsrc=exprs=$drone`:sample_rate=44100`:duration=$duration",
    "-f", "lavfi", "-i", "anoisesrc=duration=$duration`:color=brown`:amplitude=0.025`:sample_rate=44100",
    "-f", "lavfi", "-i", "aevalsrc=exprs=$bassSwell`:sample_rate=44100`:duration=$duration",
    "-f", "lavfi", "-i", "aevalsrc=exprs=$motif`:sample_rate=44100`:duration=$duration",
    "-filter_complex", $filter,
    "-map", "[out]",
    "-c:a", "libvorbis", "-q:a", "5",
    $output
)

& $ffmpeg @arguments
if ($LASTEXITCODE -ne 0) {
    throw "FFmpeg failed with exit code $LASTEXITCODE"
}

Write-Host "Generated $output"
