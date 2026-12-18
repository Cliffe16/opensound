# Oraimo Sound (JieLi RCSP) Reverse-Engineered Protocol

Target devices verified from `com.transsion.oraimosound` (`bc.d0`, `other.r`, `ub.j1`) — **all JieLi RCSP Classic Bluetooth SPP devices**:
- **TWS Earbuds**: FreePods 3C (`104`), FreePods Pro+ (`108`), AirBuds 4 (`340`), SpaceBuds Neo (`323`), SpaceBuds Neo+ (`3231`/`3232`), SpaceBuds Air+ (`3233`), SpaceBuds (`630`), SpaceBuds 2 (`631`/`6312`), SpaceBuds Fit (`6311`), SpaceBuds 2i (`620`)
- **Open-Ear**: OpenSnap N2 (`374`), OpenSnap Air (`371`), OpenSnap HAYATO (`3711`), OpenSnap 2 (`671`), OpenSnap N3 (`377`)
- **Headphones & Neckbands**: BoomPop2 (`610`), BoomPop2S (`6100`), BoomPop Air+ (`316`), BoomPop Lite (`317`), BoomPop Pro (`917`), Necklace Lite (`311`), Necklace 5 (`611`/`6111`)
- **Speakers**: SpaceBox (`300`), SpaceBox Active (`680`)
- **Generic fallback**: Any paired device advertising JieLi SPP (`df21fe2c-2515-4fdb-8886-f12c4d67927c`), Oraimo SPP (`fe010000-1234-5678-abcd-00805f9b34fb`), or standard Classic SPP (`00001101-0000-1000-8000-00805f9b34fb`)

## 1. Transport
- **Classic Bluetooth SPP (RFCOMM)** UUID: `00001101-0000-1000-8000-00805f9b34fb`
- **BLE Fallback (GATT)**:
  - Service: `0000ae00-0000-1000-8000-00805f9b34fb`
  - Write: `0000ae01-0000-1000-8000-00805f9b34fb`
  - Notify: `0000ae02-0000-1000-8000-00805f9b34fb`

## 2. Authentication (`RcspAuth`)
Before RCSP commands are accepted, a bidirectional challenge-response runs over the raw stream:
1. App sends Reset Auth Flag: `FE DC BA C0 06 00 02 00 01 EF`
2. Wait 50 ms, App sends `[0x00, appRand[16]]`
3. Device sends `[0x01, enc(appRand)[16]]` -> App verifies and replies `[0x02, 'p', 'a', 's', 's']`
4. Device sends `[0x00, devRand[16]]` -> App replies `[0x01, enc(devRand)[16]]`
5. Device sends `[0x02, 'p', 'a', 's', 's']` -> Authenticated.

Cipher: JieLi 16-round custom block cipher (`STATIC_KEY = 06 77 5F 87 91 8D D4 23 00 5D F1 D8 CF 0C 14 2B`, `MAGIC = 11 22 33 33 22 11`), verified against `libjl_bluetooth.so`.

## 3. RCSP Frame Format
```
[0xFE, 0xDC, 0xBA] [flags: 1B] [opCode: 1B] [paramLen: 2B BE] [param: paramLen B] [0xEF]
```
- `flags`: bit 7 (`0x80`) = isCommand, bit 6 (`0x40`) = needsResponse
- Command `param`: `[sn: 1B] [data...]`
- Response `param`: `[status: 1B] [sn: 1B] [data...]` (`status = 0x00` means OK)

## 4. Standard JieLi RCSP Commands
| Feature | OpCode | Payload |
|---|---|---|
| Get ADV Settings & Battery | `0xC1` | `FF FF FF FF` (mask). Returns LTV list: `0`=Battery (`[L, R, Case]`, bit7=charging, bits0..6=%), `1`=Name, `2`=KeySettings (`3*N` bytes `[keyNum, action, func]`), `3`=LED, `4`=Mic, `5`=WorkMode (`1`=Normal, `2`=Game) |
| Set ADV Settings (Keys / Game Mode / Name) | `0xC0` | LTV `[len+1, type, value...]`. `type=2` Keys, `type=5` GameMode (`[0x01]`/`[0x02]`), `type=1` Name |
| Live Battery Push | `0xC2` (Dev->App) | Bytes 14, 15, 16 = `[L, R, Case]` battery+charging bytes |
| Control ADV Broadcast | `0xC3` | `[0x00]` stop / `[0x01]` start |
| Get SysInfo (EQ & ANC) | `0x07` | `[0xFF, mask: 4B BE]`: `0x00001010`=EQ+Presets, `0x00002000`=Current ANC, `0x00004000`=All ANC Modes |
| Set SysInfo (EQ & ANC) | `0x08` | `[0xFF]` + Attr `[len+1, attrType, data...]`: `attrType=4` EQ (always fixed 11-byte non-dynamic `[mode, gain[10]]`, `-10..+10 dB`, 7 active bands padded with `0,0,0` on most models or 10 bands on SpaceBuds 630 family), `attrType=13` VoiceMode (`[mode, Lmax:2B, Rmax:2B, Lcur:2B, Rcur:2B]`, `mode: 0=Off, 1=ANC, 2=Transparency`) |
| SysInfo Push | `0x09` (Dev->App) | `[func: 1B]` + Attr list |
| Find Earbuds (Chime) | Local A2DP Audio | Oraimo earbuds do **not** emit a chime on JieLi `SearchDev (0x19)` (that opcode only boosts gain without restoring it). Instead, the app plays a local looping stereo-panned chime over Android `STREAM_MUSIC`, saves original media volume beforehand, and unconditionally restores it on stop/disconnect. |

## 5. Oraimo Custom Commands (`OpCode = 0xFF`)
Format: `[cmdId, arg...]` — for boolean toggles: `0x00`=Query, `0x01`=OFF, `0x02`=ON.

| `cmdId` | Feature | Payload / Response |
|---|---|---|
| `0x07` | Chat Mode / Speak-to-Chat | `[0x07, 0/1/2]` |
| `0x09` | Wide-Area Tap | `[0x09, 0/1/2]` |
| `0x0A` | Dual-Device (Multipoint) Switch | `[0x0A, 0/1/2]` |
| `0x0F` | Long Battery / Endurance Mode | `[0x0F, 0/1/2]` |
| `0x10` | Spatial Audio | `[0x10, 0/1/2]` |
| `0x13` | Voice Prompt | `[0x13, 0/1/2]` |
| `0x18` | Adaptive Volume | `[0x18, 0/1/2]` |
| `0x19` | Dual-Device List & Control | Query: `[0x19, 0x00]` -> `[0x19, 0x00, count, (len, mac[6], connected(0/1), utf8Name)...]`<br>Disconnect: `[0x19, 0x01, mac[6]]`<br>Connect: `[0x19, 0x02, mac[6]]`<br>Unpair: `[0x19, 0x03, mac[6]]` |
| `0x1D` | In-Ear Detection | `[0x1D, 0/1/2]` |
| `0x21` | Device Capability Bitmask | Query: `[0x21, 0x00]` -> `[0x21, bitmask...]` |
