package com.github.adriianh.ytdlpipe;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.javascriptengine.IsolateStartupParameters;
import androidx.javascriptengine.JavaScriptIsolate;
import androidx.javascriptengine.JavaScriptSandbox;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Executes yt-dlp EJS challenge scripts using Android's system V8 engine via
 * {@link JavaScriptSandbox} (JIT-accelerated, ~1-3 s) instead of the bundled
 * QuickJS interpreter (~25-40 s).
 *
 * <p>Returns {@code null} whenever V8 is unavailable, the invocation is a CLI
 * probe (e.g. {@code --version}), or evaluation fails, allowing the caller to
 * fall back transparently to {@link JavaProcRunner} with {@code libqjs.so}.
 */
public final class AndroidV8JsRunner {

    private static final String TAG = "AndroidV8JsRunner";
    private static final long SANDBOX_CONNECT_TIMEOUT_SECONDS = 5L;
    private static final long SHIM_TIMEOUT_SECONDS = 5L;
    private static final long MAX_HEAP_SIZE_BYTES = 256L * 1024L * 1024L;

    private static final String CONSOLE_SHIM =
            "globalThis.__meloOut = [];\n"
                    + "globalThis.__meloErr = [];\n"
                    + "globalThis.print = function() {\n"
                    + "  var parts = [];\n"
                    + "  for (var i = 0; i < arguments.length; i++) parts.push(String(arguments[i]));\n"
                    + "  globalThis.__meloOut.push(parts.join(' '));\n"
                    + "};\n"
                    + "globalThis.console = {\n"
                    + "  log: globalThis.print,\n"
                    + "  info: globalThis.print,\n"
                    + "  debug: globalThis.print,\n"
                    + "  warn: function() {\n"
                    + "    var parts = [];\n"
                    + "    for (var i = 0; i < arguments.length; i++) parts.push(String(arguments[i]));\n"
                    + "    globalThis.__meloErr.push(parts.join(' '));\n"
                    + "  },\n"
                    + "  error: function() {\n"
                    + "    var parts = [];\n"
                    + "    for (var i = 0; i < arguments.length; i++) parts.push(String(arguments[i]));\n"
                    + "    globalThis.__meloErr.push(parts.join(' '));\n"
                    + "  }\n"
                    + "};\n"
                    + "if (typeof globalThis.structuredClone !== 'function') {\n"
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
                    + "}\n";

    private static final Object SANDBOX_LOCK = new Object();
    private static volatile Context appContext;
    private static JavaScriptSandbox sandbox;

    private AndroidV8JsRunner() {
    }

    public static void init(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
    }

    /**
     * Attempts to run a {@code qjs} script invocation in Android's V8 sandbox.
     *
     * @return a populated {@link JavaProcRunner.Result} if V8 handled the script,
     *     or {@code null} if the caller should fall back to {@code libqjs.so}.
     */
    public static JavaProcRunner.Result tryExec(List<String> argv, byte[] stdinData, long timeoutMs) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return null;
        }
        if (argv == null || argv.isEmpty() || !isQuickJsInvocation(argv.get(0))) {
            return null;
        }
        String script = extractScript(argv, stdinData);
        if (script == null) {
            return null;
        }
        JavaScriptSandbox activeSandbox = getOrCreateSandbox();
        if (activeSandbox == null) {
            return null;
        }

        JavaScriptIsolate isolate = null;
        try {
            isolate = createIsolate(activeSandbox);
            isolate.evaluateJavaScriptAsync(CONSOLE_SHIM)
                    .get(SHIM_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            long effectiveTimeoutMs = timeoutMs > 0 ? timeoutMs : 30_000L;
            isolate.evaluateJavaScriptAsync(script)
                    .get(effectiveTimeoutMs, TimeUnit.MILLISECONDS);

            String stdoutStr = isolate.evaluateJavaScriptAsync("globalThis.__meloOut.join('\\n')")
                    .get(SHIM_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            String stderrStr = isolate.evaluateJavaScriptAsync("globalThis.__meloErr.join('\\n')")
                    .get(SHIM_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            if (stdoutStr == null || stdoutStr.isEmpty()) {
                return null;
            }

            JavaProcRunner.Result result = new JavaProcRunner.Result();
            result.stdout = (stdoutStr + "\n").getBytes(StandardCharsets.UTF_8);
            result.stderr = (stderrStr == null || stderrStr.isEmpty())
                    ? new byte[0]
                    : (stderrStr + "\n").getBytes(StandardCharsets.UTF_8);
            result.exitCode = 0;
            return result;
        } catch (Throwable t) {
            Log.w(TAG, "V8 sandbox evaluation failed, falling back to QuickJS: " + t.getMessage());
            resetSandboxIfDead(activeSandbox);
            return null;
        } finally {
            if (isolate != null) {
                try {
                    isolate.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean isQuickJsInvocation(String exe) {
        if (exe == null || exe.isEmpty()) {
            return false;
        }
        String name = new File(exe).getName();
        return "qjs".equals(name) || "libqjs.so".equals(name);
    }

    /**
     * Extracts the JS source from a {@code qjs} command line:
     * <ul>
     *   <li>{@code --version} / {@code -h} / {@code --help}: returns {@code null} so real {@code qjs} answers.</li>
     *   <li>{@code -e <code>} / {@code --eval <code>}: returns the inline code.</li>
     *   <li>{@code -} or no script path with non-empty {@code stdinData}: returns {@code stdinData}.</li>
     *   <li>Path to an existing script file: reads and returns the file contents.</li>
     * </ul>
     */
    private static String extractScript(List<String> argv, byte[] stdinData) {
        boolean readFromStdin = false;
        String scriptFilePath = null;

        for (int i = 1; i < argv.size(); i++) {
            String arg = argv.get(i);
            if ("--version".equals(arg) || "-v".equals(arg) || "-h".equals(arg) || "--help".equals(arg)) {
                return null;
            }
            if ("-e".equals(arg) || "--eval".equals(arg)) {
                return (i + 1 < argv.size()) ? argv.get(i + 1) : null;
            }
            if ("-".equals(arg)) {
                readFromStdin = true;
            } else if (!arg.startsWith("-")) {
                scriptFilePath = arg;
            }
        }

        if (scriptFilePath != null) {
            return readFileUtf8(scriptFilePath);
        }
        if (stdinData != null && stdinData.length > 0 && (readFromStdin || argv.size() >= 1)) {
            return new String(stdinData, StandardCharsets.UTF_8);
        }
        return null;
    }

    private static String readFileUtf8(String path) {
        File file = new File(path);
        if (!file.isFile()) {
            return null;
        }
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static JavaScriptSandbox getOrCreateSandbox() {
        Context ctx = appContext;
        if (ctx == null || !JavaScriptSandbox.isSupported()) {
            return null;
        }
        synchronized (SANDBOX_LOCK) {
            if (sandbox != null) {
                return sandbox;
            }
            try {
                sandbox = JavaScriptSandbox.createConnectedInstanceAsync(ctx)
                        .get(SANDBOX_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                return sandbox;
            } catch (Throwable t) {
                Log.w(TAG, "Could not connect to JavaScriptSandbox: " + t.getMessage());
                sandbox = null;
                return null;
            }
        }
    }

    private static JavaScriptIsolate createIsolate(JavaScriptSandbox activeSandbox) {
        if (activeSandbox.isFeatureSupported(JavaScriptSandbox.JS_FEATURE_ISOLATE_MAX_HEAP_SIZE)) {
            IsolateStartupParameters params = new IsolateStartupParameters();
            params.setMaxHeapSizeBytes(MAX_HEAP_SIZE_BYTES);
            return activeSandbox.createIsolate(params);
        }
        return activeSandbox.createIsolate();
    }

    private static void resetSandboxIfDead(JavaScriptSandbox failedSandbox) {
        synchronized (SANDBOX_LOCK) {
            if (sandbox == failedSandbox) {
                try {
                    sandbox.close();
                } catch (Throwable ignored) {
                }
                sandbox = null;
            }
        }
    }
}
