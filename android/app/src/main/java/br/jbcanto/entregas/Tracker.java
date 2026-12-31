package br.jbcanto.entregas;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Consulta a API do PacoteVício e avisa quando há novidade. */
final class Tracker {
    private static final long MIN = 60_000L;

    /** Atualiza o que estiver na hora. Retorna a mensagem de erro, ou "" se deu certo. */
    static synchronized String refresh(Context c, String onlyId) {
        if (Store.key(c).isEmpty()) return "Cadastre a chave da API nos Ajustes.";
        String error = "";
        JSONArray a = Store.items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null || (onlyId != null && !o.optString("id").equals(onlyId))) continue;
            if (o.optString("code").isEmpty() || o.optInt("status") >= 3) continue;
            // Sem movimentação ainda: consulta a cada 6h para poupar a cota.
            long wait = o.optJSONArray("events") == null ? 6 * 60 * MIN : 110 * MIN;
            if (onlyId == null && System.currentTimeMillis() - o.optLong("checked") < wait) continue;
            try {
                track(c, o);
            } catch (ApiError e) {
                error = e.getMessage();
                if (e.stopAll) break;
            } catch (Exception e) {
                error = "Sem conexão com o rastreio. Tente de novo.";
            }
        }
        remind(c);
        return error;
    }

    private static final class ApiError extends Exception {
        final boolean stopAll;
        ApiError(String m, boolean stop) { super(m); stopAll = stop; }
    }

    private static void track(Context c, JSONObject item) throws Exception {
        String id = item.getString("id");
        URL url = new URL("https://api.pacotevicio.dev/v1/track/"
                + URLEncoder.encode(item.getString("code"), "UTF-8"));
        HttpURLConnection h = (HttpURLConnection) url.openConnection();
        h.setConnectTimeout(15_000);
        h.setReadTimeout(35_000);
        h.setRequestProperty("X-API-Key", Store.key(c));
        h.setRequestProperty("Accept", "application/json");
        h.setRequestProperty("User-Agent", "ControleDeEntregas/1.0");
        if (!item.optString("doc").isEmpty())
            h.setRequestProperty("X-Tracking-Document", item.optString("doc"));
        int status;
        String body;
        try {
            status = h.getResponseCode();
            InputStream in = status < 300 ? h.getInputStream() : h.getErrorStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[4096];
                for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
                in.close();
            }
            body = out.toString("UTF-8");
        } finally {
            h.disconnect();
        }

        JSONObject patch = new JSONObject().put("id", id).put("checked", System.currentTimeMillis());
        if (status != 200) {
            JSONObject e = null;
            try { e = new JSONObject(body).optJSONObject("error"); } catch (JSONException ignored) { }
            String code = e == null ? "" : e.optString("code");
            if (status == 401 || status == 403)
                throw new ApiError("Chave recusada. Confira os Ajustes e o painel do PacoteVício.", true);
            if (status == 429) throw new ApiError("Limite de consultas atingido.", true);
            String msg = status == 404 ? "Ainda sem informações deste código."
                    : code.startsWith("courier_not") ? "Transportadora não suportada pelo rastreio."
                    : code.contains("document") ? "A J&T pede o SEU CPF (de quem recebe). Toque em Editar e preencha."
                    : "Rastreio indisponível agora (" + status + ").";
            Store.merge(c, patch.put("trackError", msg), false);
            throw new ApiError(msg, false);
        }

        JSONObject r = new JSONObject(body);
        JSONArray events = r.optJSONArray("events");
        if (events == null) throw new ApiError("Resposta inesperada do rastreio.", false);
        JSONObject latest = null;
        for (int i = 0; i < events.length(); i++) {
            JSONObject ev = events.getJSONObject(i);
            if (latest == null || ev.optString("timestamp").compareTo(latest.optString("timestamp")) > 0)
                latest = ev;
        }
        patch.put("trackError", "").put("events", events).put("courier", r.optString("courier"));

        JSONObject old = Store.get(c, id);
        if (old == null) return; // apagado durante a consulta
        String apiStatus = r.optString("status");
        int st = old.optInt("status");
        if (apiStatus.equals("delivered")) st = 3;
        else if (apiStatus.equals("out_for_delivery")) st = Math.max(st, 2);
        else if (latest != null && !apiStatus.equals("pending")) st = Math.max(st, 1);
        patch.put("status", st);

        String mark = latest == null ? "" : latest.optString("timestamp") + latest.optString("description");
        patch.put("mark", mark);
        Store.merge(c, patch, false);
        if (!mark.isEmpty() && !mark.equals(old.optString("mark"))) {
            String title = st == 3 ? "Entregue: " : "Novidade: ";
            notify(c, id.hashCode(), title + old.optString("name"), latest.optString("description"));
        }
    }

    /** "Chega hoje!" uma vez por dia para cada compra, a partir das 7h. */
    static void remind(Context c) {
        if (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) < 7) return;
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        JSONArray a = Store.items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null || o.optInt("status") >= 3 || today.equals(o.optString("reminded"))) continue;
            if (o.optInt("status") != 2 && !today.equals(o.optString("eta"))) continue;
            try {
                Store.merge(c, new JSONObject().put("id", o.getString("id")).put("reminded", today), false);
                notify(c, o.getString("id").hashCode() + 1, "Chega hoje! 📦", o.optString("name"));
            } catch (JSONException ignored) { }
        }
    }

    private static void notify(Context c, int id, String title, String text) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("entregas", "Entregas",
                NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        m.notify(id, new Notification.Builder(c, "entregas")
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title).setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(open).setAutoCancel(true).build());
    }
}
