(function () {
  'use strict';

  function safeText(text) {
    var value = String(text).replace(/\r\n?/g, '\n');
    return /^[\s\u0000-\u001f]*[=+\-@＝＋－＠]/.test(value) || /^[\t\r\n]/.test(value) ? "'" + value : value;
  }

  function csvCell(value) {
    return '"' + String(value ?? '').replace(/"/g, '""') + '"';
  }

  function download(records, filename) {
    var csv = '\uFEFF' + records.map(function (row) {
      return row.map(csvCell).join(',');
    }).join('\r\n') + '\r\n';

    var url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }));
    var link = document.createElement('a');
    link.href = url;
    link.download = filename.replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_');
    link.click();
    window.setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
  }

  window.CsvDownload = { safeText: safeText, download: download };
})();
