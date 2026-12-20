# Plugin Developer Guide — ANAMOL AUTOMATION SDK v1

ANAMOL AUTOMATION uses a **declarative, sandboxed plugin manifest model**. For security and Google Play compliance, arbitrary code execution (`.dex`, `.jar`, `.so`, or embedded scripts) is strictly rejected.

## Allowlisted Capabilities
1. `read_workflow_meta` — Read workflow names, tags, and block counts.
2. `add_block_template` — Provide validated JSON action templates.
3. `log_diagnostics` — Append advisory notes to local diagnostics.
4. `export_summary` — Format local stats summaries for user export.

## Sample Valid Manifest
```json
{
  "pluginId": "com.example.myplugin",
  "name": "Sample Helper",
  "version": "1.0.0",
  "author": "Developer Name",
  "description": "Adds validated helper templates.",
  "sdkApiVersion": 1,
  "minAndroidApi": 29,
  "maxAndroidApi": 37,
  "capabilities": ["read_workflow_meta", "add_block_template"]
}
```

## Validation Rules
- `pluginId` must match `^[a-z][a-z0-9_.-]{3,63}$`.
- Manifests containing `dexPath`, `nativeLib`, `jarUrl`, or `scriptCode` are rejected immediately.
- Unknown capability keys are rejected immediately.
- `sdkApiVersion` must equal `1` and the device API level must fall within `[minAndroidApi, maxAndroidApi]`.
- Users must review and approve declared capabilities before installation.
