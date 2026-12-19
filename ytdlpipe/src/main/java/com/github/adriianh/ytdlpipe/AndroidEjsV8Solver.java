package com.github.adriianh.ytdlpipe;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.javascriptengine.IsolateStartupParameters;
import androidx.javascriptengine.JavaScriptIsolate;
import androidx.javascriptengine.JavaScriptSandbox;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

/**
 * Persistent V8 isolate solver for YouTube EJS challenges on Android.
 *
 * <p>Uses a temporary high-heap V8 isolate to preprocess {@code base.js} once per
 * player version (so AST memory is immediately reclaimed), then keeps a single
 * lightweight persistent {@link JavaScriptIsolate} alive with the compiled
 * {@code sig} and {@code n} functions in memory so per-track solves take ~1-5 ms.
 */
public final class AndroidEjsV8Solver {

    private static final String TAG = "AndroidEjsV8Solver";
    private static final long SANDBOX_TIMEOUT_SECONDS = 5L;
    private static final long PREPROCESS_TIMEOUT_SECONDS = 25L;
    private static final long LOAD_TIMEOUT_SECONDS = 15L;
    private static final long SOLVE_TIMEOUT_SECONDS = 3L;
    private static final long PREPROCESS_HEAP_BYTES = 256L * 1024L * 1024L;
    private static final long SOLVER_HEAP_BYTES = 128L * 1024L * 1024L;

    private static final String POLYFILL_SHIM =
            "if (typeof globalThis.structuredClone !== 'function') {\n"
                    + "  globalThis.structuredClone = function clone(v, seen) {\n"
                    + "    if (v === null || typeof v !== 'object') return v;\n"
                    + "    if (!seen) seen = new Map();\n"
                    + "    if (seen.has(v)) return seen.get(v);\n"
                    + "    if (v instanceof Date) return new Date(v.getTime());\n"
                    + "    if (v instanceof RegExp) return new RegExp(v.source, v.flags);\n"
                    + "    if (Array.isArray(v)) {\n"
                    + "      var a = [];\n"
                    + "      seen.set(v, a);\n"
                    + "      for (var i = 0; i < v.length; i++) a[i] = clone(v[i], seen);\n"
                    + "      return a;\n"
                    + "    }\n"
                    + "    if (v instanceof Map) {\n"
                    + "      var m = new Map();\n"
                    + "      seen.set(v, m);\n"
                    + "      v.forEach(function(val, key) { m.set(clone(key, seen), clone(val, seen)); });\n"
                    + "      return m;\n"
                    + "    }\n"
                    + "    if (v instanceof Set) {\n"
                    + "      var s = new Set();\n"
                    + "      seen.set(v, s);\n"
                    + "      v.forEach(function(val) { s.add(clone(val, seen)); });\n"
                    + "      return s;\n"
                    + "    }\n"
                    + "    var o = {};\n"
                    + "    seen.set(v, o);\n"
                    + "    var keys = Object.keys(v);\n"
                    + "    for (var j = 0; j < keys.length; j++) o[keys[j]] = clone(v[keys[j]], seen);\n"
                    + "    return o;\n"
                    + "  };\n"
                    + "}\n"
                    + "if (typeof globalThis.console === 'undefined') {\n"
                    + "  var noop = function() {};\n"
                    + "  globalThis.console = { log: noop, info: noop, debug: noop, warn: noop, error: noop };\n"
                    + "}\n";

    public static final class SolveResult {
        public final String sig;
        public final String n;

        public SolveResult(String sig, String n) {
            this.sig = sig;
            this.n = n;
        }
    }

    private final Context appContext;
    private final Object lock = new Object();
    private JavaScriptSandbox sandbox;
    private JavaScriptIsolate solverIsolate;
    private String loadedPlayerId;

    public AndroidEjsV8Solver(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public boolean isSupported() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && JavaScriptSandbox.isSupported();
    }

    public boolean isPlayerLoaded(String playerId) {
        synchronized (lock) {
            return solverIsolate != null && playerId != null && playerId.equals(loadedPlayerId);
        }
    }

    /**
     * Runs {@code yt-dlp/ejs} AST preprocessing in a temporary high-heap isolate
     * and returns the reusable {@code preprocessed_player} source string.
     */
    public String preprocessPlayer(String libCode, String coreCode, String baseJs) throws Exception {
        synchronized (lock) {
            JavaScriptSandbox active = getOrCreateSandboxLocked();
            JavaScriptIsolate temp = createIsolate(active, PREPROCESS_HEAP_BYTES);
            try {
                temp.evaluateJavaScriptAsync(POLYFILL_SHIM)
                        .get(SANDBOX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                temp.evaluateJavaScriptAsync(libCode)
                        .get(PREPROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                temp.evaluateJavaScriptAsync(
                                "var __meloLib = (typeof lib !== 'undefined' && lib && lib.lib) ? lib.lib : (typeof lib !== 'undefined' ? lib : {});\n"
                                        + "globalThis.require = function(name) {\n"
                                        + "  if (__meloLib && Object.prototype.hasOwnProperty.call(__meloLib, name)) return __meloLib[name];\n"
                                        + "  throw new Error('Unknown module: ' + name);\n"
                                        + "};\n")
                        .get(SANDBOX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                temp.evaluateJavaScriptAsync(coreCode)
                        .get(PREPROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);

                String invoke =
                        "(function() {\n"
                                + "  var fn = (typeof jsc !== 'undefined' && jsc && jsc.default) ? jsc.default : jsc;\n"
                                + "  var res = fn({ type: 'player', player: " + JSONObject.quote(baseJs) + ", requests: [], output_preprocessed: true });\n"
                                + "  return (res && typeof res.preprocessed_player === 'string') ? res.preprocessed_player : '';\n"
                                + "})()";
                String preprocessed = temp.evaluateJavaScriptAsync(invoke)
                        .get(PREPROCESS_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (preprocessed == null || preprocessed.length() < 1000) {
                    throw new IllegalStateException("Empty preprocessed_player from V8 EJS");
                }
                return preprocessed;
            } catch (Throwable t) {
                resetSandboxIfDeadLocked(active);
                throw toException(t);
            } finally {
                closeQuietly(temp);
            }
        }
    }

    /**
     * Loads and compiles {@code preprocessedPlayer} once inside the persistent V8 isolate.
     */
    public boolean loadPreprocessedPlayer(String playerId, String preprocessedPlayer) throws Exception {
        synchronized (lock) {
            JavaScriptSandbox active = getOrCreateSandboxLocked();
            closeSolverIsolateLocked();
            JavaScriptIsolate isolate = createIsolate(active, SOLVER_HEAP_BYTES);
            try {
                isolate.evaluateJavaScriptAsync(POLYFILL_SHIM)
                        .get(SANDBOX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                String initScript =
                        "(function() {\n"
                                + "  var target = { sig: null, n: null };\n"
                                + "  var initFn = new Function('_result', " + JSONObject.quote(preprocessedPlayer) + ");\n"
                                + "  initFn(target);\n"
                                + "  globalThis.__meloSolver = target;\n"
                                + "  return JSON.stringify({ hasSig: typeof target.sig === 'function', hasN: typeof target.n === 'function' });\n"
                                + "})()";
                String out = isolate.evaluateJavaScriptAsync(initScript)
                        .get(LOAD_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                JSONObject json = new JSONObject(out);
                boolean ready = json.optBoolean("hasSig", false) && json.optBoolean("hasN", false);
                if (!ready) {
                    closeQuietly(isolate);
                    return false;
                }
                solverIsolate = isolate;
                loadedPlayerId = playerId;
                return true;
            } catch (Throwable t) {
                closeQuietly(isolate);
                resetSandboxIfDeadLocked(active);
                throw toException(t);
            }
        }
    }

    /**
     * Solves {@code sig} and/or {@code n} using the already-warm persistent V8 isolate.
     */
    public SolveResult solve(String sig, String nParam) throws Exception {
        synchronized (lock) {
            JavaScriptIsolate isolate = solverIsolate;
            if (isolate == null) {
                throw new IllegalStateException("Persistent V8 solver isolate is not loaded");
            }
            String sigExpr = sig != null ? JSONObject.quote(sig) : "null";
            String nExpr = nParam != null ? JSONObject.quote(nParam) : "null";
            String script =
                    "(function() {\n"
                            + "  var s = " + sigExpr + ";\n"
                            + "  var n = " + nExpr + ";\n"
                            + "  var solver = globalThis.__meloSolver;\n"
                            + "  var out = {};\n"
                            + "  if (s !== null) out.s = solver.sig(s);\n"
                            + "  if (n !== null) out.n = solver.n(n);\n"
                            + "  return JSON.stringify(out);\n"
                            + "})()";
            try {
                String raw = isolate.evaluateJavaScriptAsync(script)
                        .get(SOLVE_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                JSONObject obj = new JSONObject(raw);
                String solvedSig = obj.has("s") && !obj.isNull("s") ? obj.getString("s") : null;
                String solvedN = obj.has("n") && !obj.isNull("n") ? obj.getString("n") : null;
                return new SolveResult(solvedSig, solvedN);
            } catch (Throwable t) {
                closeSolverIsolateLocked();
                resetSandboxIfDeadLocked(sandbox);
                throw toException(t);
            }
        }
    }

    public void close() {
        synchronized (lock) {
            closeSolverIsolateLocked();
            if (sandbox != null) {
                try {
                    sandbox.close();
                } catch (Throwable ignored) {
                }
                sandbox = null;
            }
        }
    }

    private JavaScriptSandbox getOrCreateSandboxLocked() throws Exception {
        if (!isSupported()) {
            throw new IllegalStateException("Android JavaScriptSandbox is not supported on this device");
        }
        if (sandbox != null) {
            return sandbox;
        }
        sandbox = JavaScriptSandbox.createConnectedInstanceAsync(appContext)
                .get(SANDBOX_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        return sandbox;
    }

    private static JavaScriptIsolate createIsolate(JavaScriptSandbox active, long heapBytes) {
        if (active.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_ISOLATE_MAX_HEAP_SIZE)) {
            IsolateStartupParameters params = new IsolateStartupParameters();
            params.setMaxHeapSizeBytes(heapBytes);
            return active.createIsolate(params);
        }
        return active.createIsolate();
    }

    private void closeSolverIsolateLocked() {
        if (solverIsolate != null) {
            closeQuietly(solverIsolate);
            solverIsolate = null;
        }
        loadedPlayerId = null;
    }

    private void resetSandboxIfDeadLocked(JavaScriptSandbox failed) {
        if (failed != null && sandbox == failed) {
            closeSolverIsolateLocked();
            try {
                sandbox.close();
            } catch (Throwable ignored) {
            }
            sandbox = null;
        }
    }

    private static void closeQuietly(JavaScriptIsolate isolate) {
        try {
            isolate.close();
        } catch (Throwable ignored) {
        }
    }

    private static Exception toException(Throwable t) {
        if (t instanceof Exception) {
            return (Exception) t;
        }
        Log.w(TAG, "V8 EJS solver error: " + t.getMessage());
        return new IllegalStateException(t.getMessage(), t);
    }
}
