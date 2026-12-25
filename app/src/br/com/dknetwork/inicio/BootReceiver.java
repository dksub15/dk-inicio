package br.com.dknetwork.inicio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Ao ligar a TV/TV Box, abre o DK Inicio, que abre o aplicativo escolhido. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        Intent i = new Intent(context, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }
}
