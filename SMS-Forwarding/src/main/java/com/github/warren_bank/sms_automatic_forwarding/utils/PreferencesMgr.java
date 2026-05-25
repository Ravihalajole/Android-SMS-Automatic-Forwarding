package com.github.warren_bank.sms_automatic_forwarding.utils;

import com.github.warren_bank.sms_automatic_forwarding.R;

import android.content.Context;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;

public class PreferencesMgr {

  // ---------------------------------------------------------------------------
  // internal:

  private static SharedPreferences getPrefs(Context context) {
    return PreferenceManager.getDefaultSharedPreferences(context);
  }

  // ---------------------------------------------------------------------------
  // internal generic getters:

  private static String getPrefString(Context context, int pref_key_id, String default_value) {
    SharedPreferences prefs = getPrefs(context);
    String pref_key = context.getString(pref_key_id);

    return prefs.getString(pref_key, default_value);
  }

  // ---------------------------------------------------------------------------
  // public getters:

  public static String get_custom_template(Context context) {
    return getPrefString(
      context,
      /* pref_key_id   */ R.string.pref_custom_template_key,
      /* default_value */ context.getString(R.string.pref_custom_template_default_value)
    );
  }

  public static boolean is_contact_name_enabled(Context context) {
    SharedPreferences prefs = getPrefs(context);
    String pref_key = context.getString(R.string.pref_enable_contact_name_key);
    return prefs.getBoolean(pref_key, false);
  }

  public static int get_sim_slot(Context context) {
    String val = getPrefString(
      context,
      R.string.pref_sim_key,
      context.getString(R.string.pref_sim_default_value)
    );
    try {
      return Integer.parseInt(val);
    } catch (Exception e) {
      return -1;
    }
  }

  public static int get_rate_limit_per_minute(Context context) {
    String val = getPrefString(
      context,
      R.string.pref_rate_limit_key,
      context.getString(R.string.pref_rate_limit_default_value)
    );
    try {
      return Integer.parseInt(val);
    } catch (Exception e) {
      return 0;
    }
  }

  public static boolean enforce_rate_limit(Context context, int limit) {
    if (limit <= 0) return true; // 0 means disabled/unlimited

    SharedPreferences prefs = getPrefs(context);
    String history = prefs.getString("RATE_LIMIT_HISTORY", "");
    long now = android.os.SystemClock.elapsedRealtime();
    long oneMinuteAgo = now - 60000;

    java.util.ArrayList<Long> validTimestamps = new java.util.ArrayList<Long>();
    if (!history.isEmpty()) {
      String[] parts = history.split(",");
      for (String p : parts) {
        try {
          long ts = Long.parseLong(p.trim());
          if (ts >= oneMinuteAgo) {
            validTimestamps.add(ts);
          }
        } catch(Exception e) {}
      }
    }

    if (validTimestamps.size() >= limit) {
      return false; // Rate limit exceeded
    }

    validTimestamps.add(now);
    StringBuilder sb = new StringBuilder();
    for (int i=0; i<validTimestamps.size(); i++) {
      sb.append(validTimestamps.get(i));
      if (i < validTimestamps.size() - 1) sb.append(",");
    }

    SharedPreferences.Editor editor = prefs.edit();
    editor.putString("RATE_LIMIT_HISTORY", sb.toString());
    editor.apply();

    return true;
  }

}
