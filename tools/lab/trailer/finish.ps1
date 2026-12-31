# A finished mp4 (H.264, with music if there's any) out of the cut frames' video, by Windows itself: nothing to install.
param([string]$video, [string]$out, [string]$music = '', [int]$w = 1920, [int]$h = 1080, [int]$fps = 60, [int]$mbit = 24, [double]$from = 0)
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$all = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 }
$plain = ($all | Where-Object { $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
$progress = ($all | Where-Object { $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperationWithProgress`2' })[0]
function Wait-Op($op, $type) { $k = $plain.MakeGenericMethod($type).Invoke($null, @($op)); $k.Wait(-1) | Out-Null; $k.Result }
[void][Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime]
[void][Windows.Storage.StorageFolder, Windows.Storage, ContentType = WindowsRuntime]
[void][Windows.Media.Editing.MediaComposition, Windows.Media.Editing, ContentType = WindowsRuntime]
[void][Windows.Media.MediaProperties.MediaEncodingProfile, Windows.Media.MediaProperties, ContentType = WindowsRuntime]
[void][Windows.Media.Transcoding.TranscodeFailureReason, Windows.Media, ContentType = WindowsRuntime]
function Get-File($path) { Wait-Op ([Windows.Storage.StorageFile]::GetFileFromPathAsync($path)) ([Windows.Storage.StorageFile]) }
# (Its lists come through without their methods: asked for by their interface instead.)
function Add-To($list, $what, $type) { [System.Collections.Generic.ICollection`1].MakeGenericType($type).GetMethod('Add').Invoke($list, @($what)) | Out-Null }
$c = New-Object Windows.Media.Editing.MediaComposition
$clip = Wait-Op ([Windows.Media.Editing.MediaClip]::CreateFromFileAsync((Get-File $video))) ([Windows.Media.Editing.MediaClip])
Add-To $c.Clips $clip ([Windows.Media.Editing.MediaClip])
if ($music) {
    $a = Wait-Op ([Windows.Media.Editing.BackgroundAudioTrack]::CreateFromFileAsync((Get-File $music))) ([Windows.Media.Editing.BackgroundAudioTrack])
    $a.TrimTimeFromStart = [TimeSpan]::FromSeconds($from)
    Add-To $c.BackgroundAudioTracks $a ([Windows.Media.Editing.BackgroundAudioTrack])
}
$dir = Wait-Op ([Windows.Storage.StorageFolder]::GetFolderFromPathAsync((Split-Path $out))) ([Windows.Storage.StorageFolder])
$o = Wait-Op ($dir.CreateFileAsync((Split-Path $out -Leaf), [Windows.Storage.CreationCollisionOption]::ReplaceExisting)) ([Windows.Storage.StorageFile])
$p = [Windows.Media.MediaProperties.MediaEncodingProfile]::CreateMp4([Windows.Media.MediaProperties.VideoEncodingQuality]::HD1080p)
$p.Video.Width = $w; $p.Video.Height = $h; $p.Video.FrameRate.Numerator = $fps; $p.Video.FrameRate.Denominator = 1; $p.Video.Bitrate = $mbit * 1000000
$k = $progress.MakeGenericMethod([Windows.Media.Transcoding.TranscodeFailureReason], [double]).Invoke($null, @($c.RenderToFileAsync($o, [Windows.Media.Editing.MediaTrimmingPreference]::Precise, $p)))
$k.Wait(-1) | Out-Null
"$($k.Result)"
