## VNAE automatic settings verification

VNAE applies at most one allowlisted graphics change per transaction. After a successful write, the lightweight frame sampler opens a fresh 60-interval measurement window. The transaction compares the post-change p95 frame interval against the pre-change baseline.

- If the post-change p95 exceeds the baseline by more than the larger of 5% or 1 ms, VNAE rolls the setting back.
- If the sample window completes without that regression, VNAE keeps the change and allows another manual recommendation to be applied.
- If the world disconnects, the client stops, or the user runs the VNAE off/restore command, original values are restored and any pending measurement is cancelled.
- The measurement uses client-observed frame intervals; it is not a GPU timestamp and does not prove a real FPS improvement on every device.

The controller reuses fixed primitive arrays for its periodic p95 calculation. The separate verification window is only activated after an explicit apply operation.
