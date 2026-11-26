# 0002 — Camera API spike (1.21.8)

- **Status:** Verified against the mapped jar
- **Date:** 2026-11-26
- **Depends on:** `0001-architecture.md` §6.5
- **Method:** `javap` over the Loom-remapped `minecraft-clientonly-1.21.8` jar, official
  Mojang mappings. No decompiler run was needed for the signatures below.

## Why this exists

`0001-architecture.md` lists the camera integration points as "to be confirmed with
`genSources` before coding". This document replaces that guesswork with the actual
1.21.8 signatures, so M1 camera work can start without a decompile step.

## Confirmed signatures

| Class | Member | Notes |
| --- | --- | --- |
| `net.minecraft.client.renderer.GameRenderer` | `private float getFov(Camera camera, float partialTick, boolean useFovSetting)` | Single funnel for the render FOV. Called by `renderLevel`. |
| `net.minecraft.client.renderer.GameRenderer` | `private void bobView(PoseStack poseStack, float partialTick)` | View bobbing only. Hurt shake is a separate `bobHurt`. |
| `net.minecraft.client.renderer.GameRenderer` | `private void bobHurt(PoseStack poseStack, float partialTick)` | Not touched in M1. |
| `net.minecraft.client.MouseHandler` | `private void turnPlayer(double sensitivityScale)` | Vanilla smooth-camera path; uses `SmoothDouble` fields. |
| `net.minecraft.client.Options` | `public OptionInstance<Boolean> bobView()` | Vanilla setting; the user can already turn bobbing off. |
| `net.minecraft.client.Options` | `public OptionInstance<Integer> fov()` | Base FOV, do not mutate. |
| `net.minecraft.client.Options` | `public OptionInstance<Boolean> smoothCamera()` | Vanilla cinematic camera toggle. |
| `net.minecraft.client.Camera` | `public void setup(BlockGetter, Entity, boolean, boolean, float)` | Called every frame before rendering. |
| `net.minecraft.client.Camera` | `public float getXRot()`, `getYRot()`, `yaw()` | Current camera angles, read-only use. |

## Decisions

1. **Zoom** — `@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)`,
   multiply the returned value by the current zoom factor. One funnel, no per-frame
   allocation, and it composes with vanilla FOV effects instead of replacing them.
   Do not touch `Options#fov()`.
2. **No-bob** — `@Inject(method = "bobView", at = @At("HEAD"), cancellable = true)`
   and cancel when the feature is on. `bobHurt` stays intact so damage feedback is
   not lost.
3. **Smooth camera** — start by toggling the vanilla `Options#smoothCamera`
   instance. A custom strength slider is only justified if players ask for it;
   writing our own `turnPlayer` smoothing duplicates a shipped feature.
4. **Restore** — zoom factor lives in `CameraService`, is reset on key release, on
   world unload, and on feature disable. Nothing writes into vanilla options except
   the documented smooth-camera toggle, and that value is restored on disable.

## Open risk

Iris may compute its own FOV for shadow passes. The `getFov` funnel is still the
right hook, but the M1 acceptance run must include Sodium + Iris + a shader pack.
If a pack ignores the injected FOV, document it instead of patching Iris.
