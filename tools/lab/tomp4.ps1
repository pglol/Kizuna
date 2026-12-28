# Turns a recording into an H.264 MP4 (plays anywhere), with Windows' own converter.
param([string]$In, [string]$Out, [int]$Mbps = 10)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$null = [Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime], [Windows.Media.Transcoding.MediaTranscoder, Windows.Media, ContentType = WindowsRuntime], [Windows.Media.MediaProperties.MediaEncodingProfile, Windows.Media, ContentType = WindowsRuntime]
$ext = [System.WindowsRuntimeSystemExtensions].GetMethods()
function Wait-Op($op, $t) { $m = $ext | ? { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' } | select -First 1; $k = $m.MakeGenericMethod($t).Invoke($null, @($op)); $k.Wait(); $k.Result }
function Wait-Go($op) { $m = $ext | ? { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncActionWithProgress`1' } | select -First 1; $k = $m.MakeGenericMethod([double]).Invoke($null, @($op)); $k.Wait() }
$src = Wait-Op ([Windows.Storage.StorageFile]::GetFileFromPathAsync($In)) ([Windows.Storage.StorageFile])
$dir = Wait-Op ([Windows.Storage.StorageFolder]::GetFolderFromPathAsync((Split-Path $Out))) ([Windows.Storage.StorageFolder])
$dst = Wait-Op ($dir.CreateFileAsync((Split-Path $Out -Leaf), [Windows.Storage.CreationCollisionOption]::ReplaceExisting)) ([Windows.Storage.StorageFile])
$from = Wait-Op ([Windows.Media.MediaProperties.MediaEncodingProfile]::CreateFromFileAsync($src)) ([Windows.Media.MediaProperties.MediaEncodingProfile])
$to = [Windows.Media.MediaProperties.MediaEncodingProfile]::CreateMp4([Windows.Media.MediaProperties.VideoEncodingQuality]::HD1080p)
$to.Audio = $null
$to.Video.Width = $from.Video.Width; $to.Video.Height = $from.Video.Height
$to.Video.FrameRate.Numerator = $from.Video.FrameRate.Numerator; $to.Video.FrameRate.Denominator = $from.Video.FrameRate.Denominator
$to.Video.Bitrate = $Mbps * 1000000
$p = Wait-Op ((New-Object Windows.Media.Transcoding.MediaTranscoder).PrepareFileTranscodeAsync($src, $dst, $to)) ([Windows.Media.Transcoding.PrepareTranscodeResult])
if (-not $p.CanTranscode) { throw "can't convert: $($p.FailureReason)" }
Wait-Go ($p.TranscodeAsync())
