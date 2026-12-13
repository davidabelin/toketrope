/**
 * toketrope — Google Apps Script web-app endpoint.
 *
 * One POST = one tap. Body (JSON): { token, id, date: "yyyy-MM-dd", hour: 0-23, at: epochMillis }
 * The phone has already rounded the tap to its local hour; this script finds the month tab,
 * the date row and the hour column, and adds 1 to that cell. Each tap id is remembered for
 * 30 days so a retried request never counts twice. A script lock serialises concurrent taps.
 *
 * Setup: see README.md next to this file. The shared secret is the TOKEN script property,
 * never pasted into code.
 */

const SPREADSHEET_ID = '1tN57VX7Xpo-IWCC6jk3MtTT7GaM0lStXcITH3zytdK0';
const MONTH_TAB_NAMES = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'June', 'July', 'Aug', 'Sept', 'Oct', 'Nov', 'Dec'];
const DEDUPE_PREFIX = 'tap:';
const DEDUPE_KEEP_MS = 30 * 24 * 60 * 60 * 1000;
const LOCK_WAIT_MS = 25 * 1000;

function doGet() {
  return reply({ ok: true, service: 'toketrope' });
}

function doPost(e) {
  let req;
  try {
    req = JSON.parse(e.postData.contents);
  } catch (err) {
    return reply({ ok: false, error: 'bad json', retry: false });
  }

  const props = PropertiesService.getScriptProperties();
  const token = props.getProperty('TOKEN');
  if (!token || typeof req.token !== 'string' || req.token !== token) {
    return reply({ ok: false, error: 'unauthorized', retry: false });
  }

  const tap = validate(req);
  if (tap.error) return reply({ ok: false, error: tap.error, retry: false });

  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(LOCK_WAIT_MS);
  } catch (err) {
    return reply({ ok: false, error: 'busy', retry: true });
  }
  try {
    const key = DEDUPE_PREFIX + tap.id;
    const seen = props.getProperty(key);
    if (seen) {
      const previous = JSON.parse(seen);
      return reply(Object.assign({ ok: true, duplicate: true }, previous));
    }
    // Increment first, then remember the id. The gap between the two is a few
    // milliseconds inside a lock; a failure exactly there would at worst let a retry
    // count once more, which is visible in the sheet, whereas the reverse order could
    // silently lose a tap.
    const result = increment(tap);
    result.recordedAt = Date.now();
    props.setProperty(key, JSON.stringify(result));
    pruneDedupe(props);
    return reply(Object.assign({ ok: true, duplicate: false }, result));
  } catch (err) {
    return reply({ ok: false, error: String((err && err.message) || err), retry: true });
  } finally {
    lock.releaseLock();
  }
}

function validate(req) {
  const id = req.id;
  if (typeof id !== 'string' || !/^[A-Za-z0-9-]{8,64}$/.test(id)) return { error: 'bad id' };
  const date = req.date;
  if (typeof date !== 'string' || !/^\d{4}-\d{2}-\d{2}$/.test(date)) return { error: 'bad date' };
  const [y, m, d] = ymd(date);
  if (m < 1 || m > 12 || d < 1 || d > new Date(y, m, 0).getDate()) return { error: 'bad date' };
  const hour = req.hour;
  if (typeof hour !== 'number' || !Number.isInteger(hour) || hour < 0 || hour > 23) return { error: 'bad hour' };
  return { id, date, hour };
}

function increment(tap) {
  const ss = SpreadsheetApp.openById(SPREADSHEET_ID);
  const tz = ss.getSpreadsheetTimeZone();
  const target = locate(ss, tz, tap.date) || createRow(ss, tz, tap.date);
  const col = hourColumn(target.sheet, tap.hour);
  const cell = target.sheet.getRange(target.row, col);
  const current = cell.getValue();
  let n;
  if (current === '' || current === null) n = 0;
  else if (typeof current === 'number') n = current;
  else throw new Error('cell ' + target.sheet.getName() + '!' + cell.getA1Notation() + ' is not a number');
  cell.setValue(n + 1);
  SpreadsheetApp.flush();
  return {
    sheet: target.sheet.getName(),
    cell: cell.getA1Notation(),
    date: tap.date,
    hour: tap.hour,
    value: n + 1,
  };
}

// ---- locating the cell -------------------------------------------------------------------

/** Returns {sheet, row} for the date, or null. Month-named tab first, then every tab. */
function locate(ss, tz, date) {
  const monthSheet = findMonthSheet(ss, date);
  if (monthSheet) {
    const row = findDateRow(monthSheet, tz, date);
    if (row) return { sheet: monthSheet, row };
  }
  for (const sheet of ss.getSheets()) {
    if (monthSheet && sheet.getSheetId() === monthSheet.getSheetId()) continue;
    const row = findDateRow(sheet, tz, date);
    if (row) return { sheet, row };
  }
  return null;
}

/** First tab whose name starts with the month's three-letter abbreviation (Dec, Sept, July…). */
function findMonthSheet(ss, date) {
  const prefix = MONTH_TAB_NAMES[ymd(date)[1] - 1].slice(0, 3).toLowerCase();
  for (const sheet of ss.getSheets()) {
    if (sheet.getName().trim().toLowerCase().startsWith(prefix)) return sheet;
  }
  return null;
}

/** Row number whose column A is the given calendar date, or 0. */
function findDateRow(sheet, tz, date) {
  const values = columnA(sheet);
  for (let i = 0; i < values.length; i++) {
    if (dateKey(values[i], tz) === date) return i + 1;
  }
  return 0;
}

function columnA(sheet) {
  const last = sheet.getLastRow();
  if (last < 1) return [];
  return sheet.getRange(1, 1, last, 1).getValues().map((r) => r[0]);
}

function dateKey(value, tz) {
  return value instanceof Date ? Utilities.formatDate(value, tz, 'yyyy-MM-dd') : null;
}

/** Column index for the hour, read from the header row ("0:00", "8 a", "12 p", "11 p"…). */
function hourColumn(sheet, hour) {
  const headers = sheet.getRange(1, 1, 1, sheet.getLastColumn()).getDisplayValues()[0];
  for (let c = 0; c < headers.length; c++) {
    if (parseHourHeader(headers[c]) === hour) return c + 1;
  }
  throw new Error('no column for hour ' + hour + ' on tab ' + sheet.getName());
}

function parseHourHeader(text) {
  const s = String(text).trim().toLowerCase();
  let m = /^(\d{1,2}):(\d{2})$/.exec(s);
  if (m) return Number(m[1]);
  m = /^(\d{1,2})\s*([ap])m?$/.exec(s);
  if (m) {
    const h = Number(m[1]) % 12;
    return m[2] === 'p' ? h + 12 : h;
  }
  return null;
}

// ---- creating what is missing ------------------------------------------------------------

function createRow(ss, tz, date) {
  let sheet = findMonthSheet(ss, date);
  if (!sheet) sheet = createMonthSheet(ss, date);
  let row = findDateRow(sheet, tz, date);
  if (!row) row = insertDateRow(sheet, tz, date);
  return { sheet, row };
}

/** New month tab at the front, modelled on the current front tab: header row, formats, widths. */
function createMonthSheet(ss, date) {
  const template = ss.getSheets()[0];
  const [y, m] = ymd(date);
  const days = new Date(y, m, 0).getDate();
  const lastCol = Math.max(template.getLastColumn(), 26);
  const sheet = ss.insertSheet(MONTH_TAB_NAMES[m - 1], 0);

  template.getRange(1, 1, 1, lastCol).copyTo(sheet.getRange(1, 1));
  template.getRange(2, 1, 1, lastCol).copyTo(
    sheet.getRange(2, 1, days, lastCol), SpreadsheetApp.CopyPasteType.PASTE_FORMAT, false);

  const dates = [];
  const totals = [];
  for (let d = 1; d <= days; d++) {
    dates.push(['=DATE(' + y + ',' + m + ',' + d + ')']);
    totals.push(['=sum(C' + (d + 1) + ':Z' + (d + 1) + ')']);
  }
  sheet.getRange(2, 1, days, 1).setFormulas(dates);
  sheet.getRange(2, 2, days, 1).setFormulas(totals);

  for (let c = 1; c <= lastCol; c++) sheet.setColumnWidth(c, template.getColumnWidth(c));
  sheet.setFrozenRows(template.getFrozenRows());
  sheet.setFrozenColumns(template.getFrozenColumns());
  SpreadsheetApp.flush();
  return sheet;
}

/** Inserts a dated row in calendar order on an existing tab (e.g. a tab that started mid-month). */
function insertDateRow(sheet, tz, date) {
  const values = columnA(sheet);
  let after = 1; // header row
  for (let i = 1; i < values.length; i++) {
    const key = dateKey(values[i], tz);
    if (key && key < date) after = i + 1;
  }
  sheet.insertRowAfter(after);
  const row = after + 1;
  const lastCol = Math.max(sheet.getLastColumn(), 26);
  const [y, m, d] = ymd(date);
  sheet.getRange(after, 1, 1, lastCol).copyTo(
    sheet.getRange(row, 1, 1, lastCol), SpreadsheetApp.CopyPasteType.PASTE_FORMAT, false);
  sheet.getRange(row, 1).setFormula('=DATE(' + y + ',' + m + ',' + d + ')');
  sheet.getRange(row, 2).setFormula('=sum(C' + row + ':Z' + row + ')');
  SpreadsheetApp.flush();
  return row;
}

// ---- housekeeping ------------------------------------------------------------------------

function pruneDedupe(props) {
  const cutoff = Date.now() - DEDUPE_KEEP_MS;
  const all = props.getProperties();
  for (const key in all) {
    if (!key.startsWith(DEDUPE_PREFIX)) continue;
    let at = 0;
    try { at = JSON.parse(all[key]).recordedAt || 0; } catch (err) { /* malformed: drop it */ }
    if (at < cutoff) props.deleteProperty(key);
  }
}

function ymd(date) {
  return date.split('-').map(Number);
}

function reply(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
