# MASTER AUTOMATION — Blocks & Expressions Reference (`BLOCKS.md`)

## 16-Category Block Catalog (418 Reference Target)

| Category | Target Count | Status Classification |
|---|---:|---|
| Apps | 43 | Supported / Permission Req. |
| Battery & Power | 17 | Supported / Limited / Roadmap |
| Camera & Sound | 52 | Supported / Permission Req. |
| Concurrency | 7 | Supported / Limited |
| Connectivity | 51 | Supported / Limited / Permission Req. / Roadmap |
| Content | 30 | Supported / Permission Req. |
| Date & Time | 7 | Supported |
| File & Storage | 36 | Supported / Limited / Roadmap |
| Flow | 13 | Supported |
| General | 10 | Supported |
| Interface | 66 | Supported / Permission Req. |
| Location | 10 | Supported / Permission Req. / Roadmap |
| Messaging | 12 | Supported / Roadmap |
| Sensor | 15 | Supported / Limited / Roadmap |
| Settings | 24 | Supported / Permission Req. |
| Telephony | 25 | Roadmap (restricted carrier APIs) |
| **Total** | **418** | **Honest Tier-1 + Roadmap Registry** |

## 104 Expression Functions

All 103 names from the reference vocabulary plus `format` = **104 registered, tested functions** in `ExpressionEngine`:

`abs`, `acos`, `asin`, `associate`, `atan`, `atan2`, `base64Decode`, `base64Encode`, `bearing`, `bigint`, `ceil`, `celsius`, `char`, `cliEncode`, `clock`, `coalesce`, `colorRecode`, `concat`, `contains`, `convType`, `coordFormat`, `copy`, `cos`, `crc32`, `ctz`, `date`, `dateFormat`, `dateParts`, `dateParse`, `declination`, `disjoint`, `distance`, `distinct`, `durationFormat`, `exp`, `except`, `extend`, `fahrenheit`, `fileUri`, `filter`, `findAll`, `floor`, `format`, `glob`, `hexDecode`, `hexEncode`, `indexOf`, `intersect`, `jsonDecode`, `jsonEncode`, `join`, `keys`, `levenshtein`, `localTime`, `log`, `lowerCase`, `matches`, `max`, `md5`, `mimeType`, `min`, `numberFormat`, `phoneq`, `phoneFormat`, `pow`, `random`, `replaceAll`, `reverse`, `round`, `runtime`, `sha1`, `sha256`, `shuffle`, `slice`, `sift`, `sin`, `sizeFormat`, `sort`, `split`, `sqlEncode`, `sqrt`, `storage`, `substr`, `sum`, `tan`, `time`, `timeMerge`, `timePart`, `trim`, `trunc`, `type`, `undead`, `union`, `unorm`, `upperCase`, `urlDecode`, `urlEncode`, `utcTime`, `uuid4`, `values`, `vercmp`, `xmlDecode`, `xmlEncode`, `xpathEncode`.

Note: `declination` returns `0.0` on pure JVM without hardware magnetometer context; full geomagnetic calibration is documented as hardware-dependent.
