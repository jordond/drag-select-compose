// Okio (pulled in by Coil) references Node's `os` and `path` modules, which webpack 5 no longer
// polyfills. The browser demo never takes those code paths, so resolve them to empty modules.
config.resolve = config.resolve || {};
config.resolve.fallback = Object.assign({}, config.resolve.fallback, { os: false, path: false });
