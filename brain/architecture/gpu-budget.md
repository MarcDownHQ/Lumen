# GPU budget

The Thomson's GPU (Realtek, PowerVR Rogue) is the bottleneck, not the CPU. A frame has 16.7 ms.

## What a frame costs (hold, measured on the TV)

| Layer | GPU per frame |
|---|---|
| Dock, tiles, clock, date, pills (everything but the stage) | 5.2 ms |
| Field | 1.8 ms |
| Nebula (with the airglow baked in) | 0.9 ms |
| Voxels | 0.6 ms |
| Reflection | 0.3 ms |
| Voxel glows | 0.3 ms |
| Live stars, sprites, meteors | about 0 |

Total about 8.6 ms in a hold (14.3 ms before the airglow was baked). Any blended full-screen layer
costs about 5 ms; half the screen about 2.7 ms, however it is drawn. Android composites Lumen's
1920x1080 window up to the 4K panel with the GPU (`CLIENT` composition), which is normal on this TV.

## Android 8 and 9

Before Android 10, `Quads` draws meshes with `drawBitmapMesh` (decision 0010 in
[decisions.md](../decisions.md)); before Android 9, `Squares` draws plain squares as points
(decision 0011). The reference is a TCL Percee TV (MediaTek MT5891, Mali-T860, Android 8.0). It
declares 50 Hz and gives a vsync every 16.7 ms, so a frame has 16.7 ms there too.

That renderer builds every mesh again on the render thread at each frame, 24 vertices a quad, so
the render thread is the bottleneck there, before the GPU. Home at rest, medians:

| Stage | Dropped frames | Render thread | Frame (vsync to done) |
|---|---|---|---|
| Software stage layer (before `Quads`) | | | about 400 ms |
| Lit cubes as meshes, stars as points | 26-35% | 18.0 ms | 58 ms |
| Flat squares and stars as meshes (1.8.1) | 13% | 12.4 ms | 48 ms |
| Flat squares as points, stars as meshes | 1-4% | 9.0 ms | 40 ms |
| Flat squares and stars as points | 3% | 6.4 ms | 23 ms |
| No logo, no bright stars | | 5.4 ms | 12 ms |

The frame time falls by more than the render thread's share because a render thread that misses
its vsync keeps two frames queued: every frame then starts about 11 ms after its vsync, and so does
the answer to a key. At 9 ms the queue is still there; at 7 ms it is gone.

The same, moving (1.8.1, then squares and stars as points):

| Scenario | Dropped frames | Frame (vsync to done) |
|---|---|---|
| Along the dock, a key every 0.35 s | 21% -> 4% | 55 -> 27 ms |
| Down to the grid and back | 24% -> 8% | 56 -> 40 ms |
| A tile's menu, opened and closed | 13% -> 3% | 48 -> 23 ms |
| The settings pill's menu, opened and closed | 11% -> 4% | 46 -> 23 ms |

What is left at rest is the UI thread (about 6 ms: the stage's update and the clock, which redraws
every frame); the logo and the bright stars now cost the render thread about 1 ms over an empty
sky. The scroll to the grid stays the worst case: its frames still start 7 ms late.

## Measuring

- Per-frame data: `adb shell dumpsys gfxinfo com.arzaroth.lumen framestats`, polled every second.
- GPU busy per frame: `GpuCompleted - max(SwapBuffers, previous GpuCompleted)`.
  `GpuCompleted - IssueDrawCommandsStart` is latency (two frames in flight), not cost.
- Dropped frames: the vsyncs skipped between consecutive `IntendedVsync`, over all the vsyncs. The
  period is the usual gap between them, not the refresh rate the TV declares.
- Where the time goes: `DrawStart` to `SyncQueued` is the UI thread, `IssueDrawCommandsStart` to
  `SwapBuffers` the render thread, `IntendedVsync` to `HandleInputStart` how late the frame started.
- Press keys with `sendevent` on the TV's keyboard device (`getevent -pl` names it), from one shell
  script pushed to the TV: `input keyevent` starts a VM for every key and its load shows in the
  frames.
- To attribute cost, a diagnostic build reads a global setting (`adb shell settings put global ...`)
  to skip layers or pin an exit, and logs phase changes; never commit it.
- A new install starts on the full look and `adapt` takes it down in the first seconds: wait for
  `stage quality` in `logcat -s lumen` to settle before measuring.
- After hours of uptime the TV degrades (the main thread starts each frame ~12 ms late, 19% late
  frames for any build); a reboot clears it. Measure after a reboot.

## Rules

- No new blended full-screen layer; bake static content into an existing one.
- Blit the field on whole pixels.
- Cap counts that scale with the logo (`CAP`, `GHOST_CAP`) and spark bursts.
- Sparks that linger draw over the next entrance: keep them short.

## Sources

- `lumen/src/com/arzaroth/lumen/Cosmos.java`, `Stage.java`, `Quads.java`, `Squares.java`
- `scripts/frames.sh`
