package com.my.bot;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.ScriptableObject;

public class Bot {
    public interface Sender { void send(String room, String text); }

    public static class Replier {
        private final String room; private final Sender out;
        Replier(String room, Sender out) { this.room = room; this.out = out; }
        public void reply(String text) { out.send(room, text); }
        public void reply(String r, String text) { out.send(r, text); }
    }

    public static class Logger {
        public void d(Object o) { log("D " + o); }
        public void i(Object o) { log("I " + o); }
        public void e(Object o) { log("E " + o); }
    }

    static final StringBuilder LOG = new StringBuilder();
    private static ScriptableObject scope;

    static synchronized void log(String s) {
        LOG.insert(0, s + "\n");
        if (LOG.length() > 4000) LOG.setLength(4000);
    }

    static File file(Context c) { return new File(c.getFilesDir(), "bot.js"); }

    static String load(Context c) {
        try { return new String(Files.readAllBytes(file(c).toPath()), StandardCharsets.UTF_8); }
        catch (IOException e) {
            return "function response(room, msg, sender, isGroupChat, replier) {\n  if (msg == \"핑\") replier.reply(\"퐁!\");\n}\n";
        }
    }

    private static org.mozilla.javascript.Context enter() {
        org.mozilla.javascript.Context cx = org.mozilla.javascript.Context.enter();
        cx.setOptimizationLevel(-1);
        cx.setLanguageVersion(org.mozilla.javascript.Context.VERSION_ES6);
        return cx;
    }

    static synchronized boolean compile(Context c) {
        org.mozilla.javascript.Context cx = enter();
        try {
            scope = null;
            ScriptableObject s = cx.initStandardObjects();
            ScriptableObject.putProperty(s, "Log", org.mozilla.javascript.Context.javaToJS(new Logger(), s));
            cx.evaluateString(s, load(c), "bot.js", 1, null);
            scope = s;
            log("컴파일 성공");
            return true;
        } catch (Exception e) {
            log("컴파일 오류: " + e.getMessage());
            return false;
        } finally { org.mozilla.javascript.Context.exit(); }
    }

    static synchronized void run(Context c, String room, String msg, String sender, boolean group, Sender out, String pkg) {
        if (scope == null && !compile(c)) return;
        org.mozilla.javascript.Context cx = enter();
        try {
            Object f = scope.get("response", scope);
            if (!(f instanceof Function)) { log("response 함수가 없어요"); return; }
            ((Function) f).call(cx, scope, scope,
                new Object[]{room, msg, sender, group, new Replier(room, out), null, pkg});
        } catch (Exception e) {
            log("실행 오류: " + e.getMessage());
        } finally { org.mozilla.javascript.Context.exit(); }
    }
}
