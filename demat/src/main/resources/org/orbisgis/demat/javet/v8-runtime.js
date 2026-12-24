// demat: what vega needs and a bare V8 runtime (Javet V8 mode) does not have: console, structuredClone, timers.
(function (g) {
  if (typeof g.console === 'undefined') {
    var noop = function () {};
    g.console = { log: noop, info: noop, debug: noop, warn: noop, error: noop, trace: noop };
  }
  if (typeof g.structuredClone === 'undefined') {
    g.structuredClone = function (value) {
      var seen = new Map();
      function clone(v) {
        if (v === null || typeof v !== 'object') return v;
        if (seen.has(v)) return seen.get(v);
        var c;
        if (v instanceof Date) return new Date(v.getTime());
        if (v instanceof RegExp) return new RegExp(v.source, v.flags);
        if (v instanceof Map) { c = new Map(); seen.set(v, c); v.forEach(function (x, k) { c.set(clone(k), clone(x)); }); return c; }
        if (v instanceof Set) { c = new Set(); seen.set(v, c); v.forEach(function (x) { c.add(clone(x)); }); return c; }
        if (ArrayBuffer.isView(v)) return v.slice();
        c = Array.isArray(v) ? [] : {}; seen.set(v, c);
        Object.keys(v).forEach(function (k) { c[k] = clone(v[k]); });
        return c;
      }
      return clone(value);
    };
  }
  if (typeof g.setTimeout === 'undefined') {
    // Timers on a virtual clock, run one by one by the engine (__dematRunTimer) once the microtasks are done,
    // as an event loop would: vega waits for its resources (links, images) with setTimeout
    var timers = [], lastId = 0, now = 0;
    g.setTimeout = function (f, delay) {
      var args = Array.prototype.slice.call(arguments, 2);
      timers.push({ id: ++lastId, at: now + Math.max(0, +delay || 0), f: f, args: args });
      return lastId;
    };
    g.clearTimeout = function (id) { timers = timers.filter(function (t) { return t.id !== id; }); };
    // Interval timers serve the interactions (brushes, animations): no effect on a static rendering
    g.setInterval = function () { return 0; };
    g.clearInterval = function () {};
    g.__dematRunTimer = function () {
      if (timers.length === 0) return false;
      var next = 0;
      for (var i = 1; i < timers.length; i++) {
        if (timers[i].at < timers[next].at || (timers[i].at === timers[next].at && timers[i].id < timers[next].id)) next = i;
      }
      var t = timers.splice(next, 1)[0];
      now = t.at;
      if (typeof t.f === 'function') t.f.apply(null, t.args);
      return true;
    };
  }
})(this);
