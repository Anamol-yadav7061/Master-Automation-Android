# ANAMOL AUTOMATION — Phase 5 Known Limitations

- **Doze & OEM Battery Optimizations**: Exact alarm scheduling may be deferred by Android Doze or Xiaomi HyperOS/MIUI battery savers unless the user sets battery usage to Unrestricted.
- **On-Demand Monitoring**: Battery and network checks run on-demand rather than holding persistent background wake locks or polling loops.
- **Execution Replay**: Replay stores event timelines for post-run inspection only and does not automatically re-dispatch gestures.
- **Queue Execution**: Queue items are managed in memory with deterministic ordering and emergency stop; queued items reset if the OS terminates the app process.
