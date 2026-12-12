# Apps Script endpoint — one-time setup

Everything below happens in the browser, signed in as the Google account that owns the sheet.
Takes a few minutes. Done once; redeploy only if `Code.gs` changes.

1. Open the spreadsheet → **Extensions ▸ Apps Script**. A bound script project opens.
2. Replace the contents of `Code.gs` with this folder's `Code.gs`. Save (Ctrl+S).
3. **Project Settings** (gear icon):
   - tick **Show "appsscript.json" manifest file in editor**, go back to the editor, open
     `appsscript.json` and replace it with this folder's copy (sets the America/Denver time
     zone and the web-app access mode). Save.
   - under **Script Properties** ▸ *Add script property*: name `TOKEN`, value = a long random
     string. Generate one in PowerShell with
     `-join ((1..40) | ForEach-Object { '{0:x}' -f (Get-Random -Max 16) })`.
     This same value goes in `local.properties` as `toketrope.token`.
4. **Deploy ▸ New deployment** ▸ type **Web app** ▸ Execute as **Me**, Who has access
   **Anyone** ▸ Deploy. Authorise when prompted (it asks for Sheets access because the script
   edits the sheet as you). Copy the **Web app URL** (ends in `/exec`) into `local.properties`
   as `toketrope.endpoint`.
5. Test from PowerShell (replace URL and TOKEN). Expect `{"ok":true,...,"value":N}`, and the
   same id sent twice returns `"duplicate":true` without changing the sheet:

   ```powershell
   $body = '{"token":"TOKEN","id":"test-0001","date":"2026-12-12","hour":21,"at":0}'
   curl.exe -sS -L -X POST -H "Content-Type: application/json" --data $body "URL"
   ```

   Remove the test increment from the sheet afterwards (or pick a cell you don't mind).

## Behaviour

- Looks for the month tab by name prefix (`Dec`, `Sept`, `July` all work), then for the date in
  column A and the hour in the header row (`0:00` … `8 a` … `12 p` … `11 p`). Adds 1.
- Missing month tab → creates it at the front, copying the header, formats and widths of the
  current front tab, with `=DATE()` in column A and `=sum(C:Z)` in column B for every day.
- Missing date row on an existing tab → inserts one in calendar order.
- Same tap id within 30 days → `duplicate: true`, no change. Concurrent taps are serialised.
- Anything unexpected (text in the target cell, no header for the hour) → `ok: false` with the
  reason; the phone keeps the tap queued and shows the message.

**Redeploying after a code change:** Deploy ▸ Manage deployments ▸ pencil ▸ Version: *New
version* ▸ Deploy. The URL stays the same.
