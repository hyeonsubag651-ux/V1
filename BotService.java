package com.my.bot;

import android.app.Notification;
import android.app.RemoteInput;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import java.util.*;
import java.util.concurrent.*;

public class BotService extends NotificationListenerService {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Map<String, Notification.Action> rooms = new ConcurrentHashMap<>();

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!"com.kakao.talk".equals(sbn.getPackageName())) return;
        if (!getSharedPreferences("bot", MODE_PRIVATE).getBoolean("on", false)) return;
        Notification n = sbn.getNotification();
        List<Notification.Action> actions = new ArrayList<>(new Notification.WearableExtender(n).getActions());
        if (n.actions != null) actions.addAll(Arrays.asList(n.actions));
        Notification.Action reply = null;
        for (Notification.Action a : actions)
            if (a.getRemoteInputs() != null && a.getRemoteInputs().length > 0) { reply = a; break; }
        if (reply == null) return;

        Bundle x = n.extras;
        CharSequence title = x.getCharSequence(Notification.EXTRA_TITLE);
        CharSequence text = x.getCharSequence(Notification.EXTRA_TEXT);
        CharSequence sub = x.getCharSequence(Notification.EXTRA_SUB_TEXT);
        if (title == null || text == null) return;
        String sender = title.toString();
        String room = sub != null ? sub.toString() : sender;
        rooms.put(room, reply);
        Bot.log("[" + room + "] " + sender + ": " + text);
        worker.execute(() -> Bot.run(this, room, text.toString(), sender, sub != null, this::send, sbn.getPackageName()));
    }

    private void send(String room, String text) {
        Notification.Action a = rooms.get(room);
        if (a == null) { Bot.log("답장할 수 없는 방: " + room); return; }
        Intent i = new Intent();
        Bundle b = new Bundle();
        for (RemoteInput r : a.getRemoteInputs()) b.putCharSequence(r.getResultKey(), text);
        RemoteInput.addResultsToIntent(a.getRemoteInputs(), i, b);
        try { a.actionIntent.send(this, 0, i); }
        catch (Exception e) { Bot.log("전송 실패: " + e.getMessage()); }
    }
}
