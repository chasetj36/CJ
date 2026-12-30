(function () {
  'use strict';

  var host = document.getElementById('resultCard');
  if (!host) return;
  var esc = window.APP.esc;

  function totalScore(record) {
    var precision = Math.max(0, Math.min(2, Number(record.decimalPlaces) || 0));
    return Number(record.score).toFixed(precision);
  }

  function componentList(components) {
    if (!components) return [];
    if (components.parts) return components.parts;
    return [
      { name: '平时成绩', score: components.usualScore, weight: components.usualWeight },
      { name: '期末成绩', score: components.examScore, weight: 100 - components.usualWeight }
    ];
  }

  function partScore(score) {
    return score == null ? '无分数记录' : String(score);
  }

  function changeLabel(label) {
    return '<span class="publication-change">' + esc(label) + '</span>';
  }

  function removedComponents(names) {
    return changeLabel('本次未保留分项') + ' ' + Array.from(names, esc).join('、');
  }

  function componentDetails(current, previous) {
    var parts = componentList(current.components);
    var previousParts = componentList(previous?.components);
    if (!parts.length) {
      var removed = previousParts.length
        ? ' ' + removedComponents(previousParts.map(function (part) { return part.name; }))
        : '';
      return '<p class="insight-note">本次仅留存总评。' + removed + '</p>';
    }

    // 快照分项没有固定编号，按名称对照。更名体现为新增和移除。
    var previousByName = new Map(previousParts.map(function (part) { return [part.name, part]; }));
    var rows = parts.map(function (part) {
      var old = previousByName.get(part.name);
      previousByName.delete(part.name);

      var changes = [];
      if (old) {
        if (old.score !== part.score) changes.push('分数原为 ' + partScore(old.score));
        if (old.weight !== part.weight) changes.push('权重原为 ' + old.weight + '%');
      } else if (previousParts.length) {
        changes.push('新增分项');
      }

      return '<div><dt>' + esc(part.name) + '</dt><dd><strong>' + esc(partScore(part.score)) + '</strong>' +
        '<span>权重 ' + esc(part.weight) + '%</span>' +
        (changes.length ? changeLabel(changes.join(' · ')) : '') + '</dd></div>';
    }).join('');

    var comparison = '';
    if (previousByName.size) {
      comparison = '<p>' + removedComponents(previousByName.keys()) + '</p>';
    } else if (previous && !previousParts.length) {
      comparison = '<p class="insight-note">上一次仅留存总评。</p>';
    }

    return '<details class="publication-components"><summary>查看本次分项成绩</summary>' +
      '<dl class="result-components" aria-label="本次公布分项成绩">' + rows + '</dl>' +
      comparison + '</details>';
  }

  function publicationItem(record, previous, index) {
    var baseline = record.source === 'baseline';
    var sameResult = previous && Number(record.score) === Number(previous.score) &&
      JSON.stringify(record.components) === JSON.stringify(previous.components);
    var totalChange = previous && Number(record.score) !== Number(previous.score)
      ? changeLabel('总评由 ' + totalScore(previous) + ' 变为 ' + totalScore(record)) : '';

    return '<article class="publication-item" data-publication-id="' + esc(record.id) + '"><div><strong>' +
      esc(totalScore(record)) + '</strong>' +
      '<span class="chip ' + (baseline ? 'chip-plain' : 'chip-blue') + '">' +
      (baseline ? '启用时留存' : !previous ? '首次公布' : sameResult ? '再次公布' :
        index === 0 ? '最新正式更正' : '正式更正') + '</span>' + totalChange + '</div>' +
      '<p>' + esc(record.teacherName) + ' · ' + esc(record.publishedAt) + '</p>' +
      '<p class="message-text">' + esc(record.note || (previous ? '教师确认公布' : '首次留存的正式公布结果')) + '</p>' +
      componentDetails(record, previous) + '</article>';
  }

  function load(details) {
    if (details.dataset.loading === 'true') return;
    details.dataset.loading = 'true';
    var list = details.querySelector('.publication-list');
    list.innerHTML = '<p class="insight-note">正在读取正式公布记录…</p>';
    var publicationId = details.dataset.targetPublication;
    window.API.get('my/publications', { courseId: details.dataset.courseId, publicationId: publicationId }).then(function (rows) {
      list.innerHTML = (rows || []).map(function (record, index) {
        return publicationItem(record, rows[index + 1], index);
      }).join('') || '<p class="insight-note">暂无留存的公布记录。后续正式确认后会在这里记录。</p>';
      details.dataset.loaded = 'true';
      if (publicationId && details.isConnected) {
        delete details.dataset.targetPublication;
        var target = list.querySelector('[data-publication-id="' + publicationId + '"]');
        if (!target) {
          details.open = false;
          details.dispatchEvent(new Event('publication-unavailable', { bubbles: true }));
          return;
        }
        target.classList.add('publication-target');
        target.tabIndex = -1;
        target.focus({ preventScroll: true });
        target.scrollIntoView({ block: 'center' });
      }
    }).catch(function (err) {
      if (publicationId && [400, 403, 404].includes(err.status)) {
        delete details.dataset.targetPublication;
        details.open = false;
        list.replaceChildren();
        details.dispatchEvent(new Event('publication-unavailable', { bubbles: true }));
        return;
      }
      list.innerHTML = '<p class="insight-note">' + esc(err.message) + '</p>' +
        '<button type="button" class="btn btn-ghost btn-sm" data-retry-publications>重试</button>';
    }).finally(function () {
      details.dataset.loading = 'false';
    });
  }

  host.addEventListener('toggle', function (event) {
    var details = event.target;
    if (details.matches('details.publication-history') && details.open && details.dataset.loaded !== 'true') {
      load(details);
    }
  }, true);

  host.addEventListener('click', function (event) {
    var button = event.target.closest('[data-retry-publications]');
    if (button) load(button.closest('details'));
  });
})();
