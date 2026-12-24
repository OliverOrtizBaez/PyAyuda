package org.pyayuda;

import android.app.Service;
import android.content.Intent;
import android.os.*;
import android.os.Process;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;

public class RunnerService extends Service {
  @Override public IBinder onBind(Intent i) { return null; }

  @Override public int onStartCommand(Intent i, int flags, int id) {
    if (i == null) return START_NOT_STICKY;
    Messenger reply = i.getParcelableExtra("reply");
    send(reply, 0, Process.myPid(), null);
    // Hilo con pila de 8 MB para que la recursión lance RecursionError
    new Thread(null, () -> {
      String json;
      try {
        if (!Python.isStarted()) Python.start(new AndroidPlatform(this));
        json = Python.getInstance().getModule("runner")
            .callAttr("run", i.getStringExtra("code"), i.getStringExtra("input")).toString();
      } catch (Throwable t) {
        json = "{\"out\":\"" + getString(R.string.run_fail) + "\"}";
      }
      send(reply, 1, 0, json);
    }, "python", 8L << 20).start();
    return START_NOT_STICKY;
  }

  private void send(Messenger to, int what, int pid, String json) {
    Message m = Message.obtain(null, what, pid, 0);
    m.getData().putString("json", json);
    try { to.send(m); } catch (RemoteException ignored) { }
  }
}
