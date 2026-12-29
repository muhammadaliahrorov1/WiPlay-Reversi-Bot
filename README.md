# WiPlay Reversi Bot

Android uchun Reversi (Othello) o‘yini va aqlli AI yordamchisi.

## Imkoniyatlar

- **AI bilan o‘ynash** — 4 ta qiyinlik darajasi (`Oson`, `O‘rta`, `Qiyin`, `Ekspert`), Qora yoki Oq rangni tanlash.
- **Tahlil rejimi** — ixtiyoriy taxta holatini terib, eng yaxshi yurishni bir bosishda ko‘rish.
- **Kuchli AI dvigatel** (`ReversiEngine`) — Alpha-Beta pruning bilan Negamax algoritmi, burchak/chekka baholash, mobillik (yurishlar soni) va o‘yin oxirida aniq hisob-kitob.
- **Qulay interfeys** — jonli hisob, mumkin bo‘lgan yurishlar nuqtalari, oxirgi yurish va tavsiya qilingan yurish belgisi, hamda **Ortga** (Undo) tarixi.
- **Accessibility xizmati** — holat ko‘rsatkichi va tizim sozlamalariga tezkor o‘tish tugmasi (`BotAccessibilityService`).

## APK yig‘ish (Build)

Loyiha `main` branchiga push qilinganda GitHub Actions avtomatik ravishda debug APK tayyorlaydi:
- GitHub repository → **Actions** → **Build WiPlay Reversi Bot** → **Artifacts** → `WiPlay-Reversi-Bot-APK`.

Lokal yig‘ish uchun:

```bash
gradle assembleDebug
```