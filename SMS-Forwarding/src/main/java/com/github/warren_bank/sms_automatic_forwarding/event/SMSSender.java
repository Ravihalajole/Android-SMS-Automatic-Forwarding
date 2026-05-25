package com.github.warren_bank.sms_automatic_forwarding.event;

import com.github.warren_bank.sms_automatic_forwarding.R;
import com.github.warren_bank.sms_automatic_forwarding.utils.PreferencesMgr;

import android.content.Context;
import android.telephony.SmsManager;
import java.util.ArrayList;

public final class SMSSender {

  public static void forward(Context context, ArrayList<String> recipients, String sender_phone_number, String sender_contact_name, String body) {
    int rateLimit = PreferencesMgr.get_rate_limit_per_minute(context);
    if (rateLimit > 0 && !PreferencesMgr.enforce_rate_limit(context, rateLimit)) {
      android.util.Log.w("SMSSender", "Rate limit exceeded. Message from " + sender_phone_number + " dropped.");
      return;
    }

    SmsManager sms = SmsManager.getDefault();
    int simSlot = PreferencesMgr.get_sim_slot(context);

    if (simSlot >= 0 && android.os.Build.VERSION.SDK_INT >= 22) {
      try {
        if (android.os.Build.VERSION.SDK_INT < 23 || context.checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
          android.telephony.SubscriptionManager subscriptionManager = android.telephony.SubscriptionManager.from(context);
          java.util.List<android.telephony.SubscriptionInfo> activeSubscriptionInfoList = subscriptionManager.getActiveSubscriptionInfoList();
          if (activeSubscriptionInfoList != null) {
            for (android.telephony.SubscriptionInfo info : activeSubscriptionInfoList) {
              if (info.getSimSlotIndex() == simSlot) {
                sms = android.telephony.SmsManager.getSmsManagerForSubscriptionId(info.getSubscriptionId());
                break;
              }
            }
          }
        }
      } catch (Exception e) {
        android.util.Log.e("SMSSender", "Failed to select specific SIM", e);
      }
    }

    String sender = context.getString(R.string.sms_sender_heading);
    if ((sender_contact_name != null) && !sender_contact_name.isEmpty()) {
      sender += "\n  " + sender_contact_name;
    }
    sender += "\n  " + sender_phone_number;

    String template = PreferencesMgr.get_template(context);
    String message  = template.equals(context.getString(R.string.pref_template_value_prefix))
      ? (sender + "\n\n" + body)
      : (body   + "\n\n" + sender);

    ArrayList<String> parts = sms.divideMessage(message);

    // cleanup
    body    = null;
    sender  = null;
    message = null;

    if (parts == null || parts.isEmpty()) {
      return;
    }

    String recipient;
    for (int i=0; i < recipients.size(); i++) {
      try {
        recipient = recipients.get(i);
        if (recipient != null && !recipient.trim().isEmpty()) {
          sms.sendMultipartTextMessage(recipient.trim(), null, parts, null, null);
        }
      }
      catch(Exception e) { continue; }
    }
  }
}
