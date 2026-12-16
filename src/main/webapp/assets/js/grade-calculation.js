(function () {
  'use strict';

  function scoreUnits(raw, maximum) {
    var text = raw.trim();
    if (!text) return null;
    if (!/^\d+(\.\d{1,2})?$/.test(text)) return NaN;
    var value = Math.round(Number(text) * 100);
    return value <= maximum ? value : NaN;
  }

  function weightedScore(usual, exam, weight, maximum, decimals) {
    return roundTotal(usual * weight + exam * (100 - weight), maximum, decimals);
  }

  function roundTotal(numerator, maximum, decimals) {
    var step = 10 ** (2 - decimals);
    var denominator = step * 100;
    // Integer arithmetic rounds exact half values at the course's recording precision.
    var rounded = Math.floor((numerator + denominator / 2) / denominator);
    var allowed = Math.floor(maximum / step);
    return String(Math.min(rounded, allowed) / (10 ** decimals));
  }

  function evaluateParts(inputs, scheme, course) {
    var maximum = Math.round(Number(course.maxScore) * 100);
    var scores = inputs.map(function (text) { return scoreUnits(text, maximum); });
    var error = scores.some(Number.isNaN);
    var started = scores.some(function (score) { return score !== null; });
    var incomplete = started && !error && scores.some(function (score, index) {
      return score === null && scheme[index].weight > 0;
    });
    var parts = scheme.map(function (part, index) {
      return { name: part.name, weight: part.weight, score: scores[index] === null ? null : scores[index] / 100 };
    });
    var numerator = scores.reduce(function (sum, score, index) { return sum + (score ?? 0) * scheme[index].weight; }, 0);
    return {
      error: error, incomplete: incomplete, components: { parts: parts },
      result: started && !error && !incomplete ? roundTotal(numerator, maximum, Number(course.decimalPlaces)) : ''
    };
  }

  function sameParts(left, right) {
    if (!left || !right) return left == null && right == null;
    return left.length === right.length && left.every(function (part, index) {
      var other = right[index];
      return part.name === other.name && part.weight === other.weight &&
        (part.score == null || other.score == null ? part.score == other.score : Number(part.score) === Number(other.score));
    });
  }

  function partSummary(parts) {
    return parts.map(function (part) { return part.name + ' ' + (part.score ?? '—') + '（' + part.weight + '%）'; }).join('，');
  }

  window.GradeCalculation = {
    scoreUnits: scoreUnits, weightedScore: weightedScore,
    evaluateParts: evaluateParts, sameParts: sameParts, partSummary: partSummary
  };
})();
