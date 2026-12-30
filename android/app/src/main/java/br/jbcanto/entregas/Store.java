package br.jbcanto.entregas;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Dados do app no aparelho. A tela e o serviço em segundo plano passam por aqui. */
final class Store {
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("entregas", Context.MODE_PRIVATE);
    }
    static String key(Context c) { return prefs(c).getString("key", ""); }
    static void setKey(Context c, String k) { prefs(c).edit().putString("key", k.trim()).apply(); }

    static synchronized JSONArray items(Context c) {
        try { return new JSONArray(prefs(c).getString("items", "[]")); }
        catch (JSONException e) { return new JSONArray(); }
    }
    private static void write(Context c, JSONArray a) {
        prefs(c).edit().putString("items", a.toString()).apply();
    }
    static synchronized JSONObject get(Context c, String id) {
        JSONArray a = items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && o.optString("id").equals(id)) return o;
        }
        return null;
    }
    /** Grava só os campos recebidos, sem apagar o que o outro lado atualizou. */
    static synchronized void merge(Context c, JSONObject patch, boolean create) throws JSONException {
        JSONArray a = items(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            if (!o.optString("id").equals(patch.getString("id"))) continue;
            java.util.Iterator<String> it = patch.keys();
            while (it.hasNext()) { String k = it.next(); o.put(k, patch.get(k)); }
            write(c, a);
            return;
        }
        if (create) { a.put(patch); write(c, a); }
    }
    static synchronized void remove(Context c, String id) {
        JSONArray a = items(c), out = new JSONArray();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && !o.optString("id").equals(id)) out.put(o);
        }
        write(c, out);
    }
}
