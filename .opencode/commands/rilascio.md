---
description: Propone la sequenza di rilascio con release, senza eseguirla
agent: release
subagent: true
---

Usa `release` per: $ARGUMENTS. Verifica i gate H2-H4; se mancano emetti `RELEASE: NON AUTORIZZATA`. Se sono superati, proponi i comandi git in un unico blocco PowerShell senza eseguirli.
