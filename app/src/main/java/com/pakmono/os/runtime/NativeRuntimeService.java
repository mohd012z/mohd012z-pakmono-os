package com.pakmono.os.runtime;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import com.pakmono.os.core.NativeProbe;

/** Bound diagnostics endpoint. Never reports a guest running without an engine. */
public final class NativeRuntimeService extends Service {
    public static final int STATUS = 1;
    private HandlerThread worker;
    private Messenger endpoint;

    @Override public void onCreate() {
        super.onCreate();
        worker = new HandlerThread("pakmono-runtime");
        worker.start();
        endpoint = new Messenger(new Handler(worker.getLooper(), this::handle));
    }

    private boolean handle(Message request) {
        if (request.what != STATUS || request.replyTo == null) return false;
        Message response = Message.obtain(null, STATUS);
        Bundle data = new Bundle();
        data.putInt("pid", android.os.Process.myPid());
        data.putBoolean("engineAvailable", false);
        data.putString("diagnostics", NativeProbe.status());
        response.setData(data);
        try { request.replyTo.send(response); }
        catch (RemoteException ignored) { /* Client disconnected. */ }
        return true;
    }

    @Override public IBinder onBind(Intent intent) { return endpoint.getBinder(); }

    @Override public void onDestroy() {
        worker.quitSafely();
        super.onDestroy();
    }
}
