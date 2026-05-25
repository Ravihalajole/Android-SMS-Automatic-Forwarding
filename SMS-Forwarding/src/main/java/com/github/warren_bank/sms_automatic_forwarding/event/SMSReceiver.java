package com.github.warren_bank.sms_automatic_forwarding.event;

import com.github.warren_bank.sms_automatic_forwarding.R;
import com.github.warren_bank.sms_automatic_forwarding.data_model.Contacts;
import com.github.warren_bank.sms_automatic_forwarding.data_model.Preferences;
import com.github.warren_bank.sms_automatic_forwarding.data_model.RecipientListItem;
import com.github.warren_bank.sms_automatic_forwarding.utils.PreferencesMgr;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;
import java.util.ArrayList;

public class SMSReceiver extends BroadcastReceiver {
  private static final String TAG          = "SMSReceiver";
  private static final String SMS_RECEIVED = "android.provider.Telephony.SMS_RECEIVED";

  public void onReceive(final Context context, Intent intent) {
    if (!Preferences.isEnabled(context))
      return;

    final String action = intent.getAction();
    final Bundle extras = intent.getExtras();

    if (extras == null)
      return;

    final ArrayList<RecipientListItem> listItems = Preferences.getRecipientListItems(context);

    if (listItems.isEmpty())
      return;

    if (action.equals(SMS_RECEIVED)) {
      final PendingResult pendingResult = goAsync();

      new Thread(new Runnable() {
        @Override
        public void run() {
          try {
            final SmsMessage[] messages = get_SmsMessages(extras);

            if (messages.length == 0) return;

            String sender_phone_number = null;
            StringBuilder fullBody = new StringBuilder();

            // Aggregate all message parts first
            for (SmsMessage message : messages) {
              if (message == null)
                continue;

              try {
                if (sender_phone_number == null) {
                  String address = message.getOriginatingAddress();
                  if (address != null) {
                    sender_phone_number = address.trim();
                  }
                }

                String bodyPart = message.getMessageBody();
                if (bodyPart != null) {
                  fullBody.append(bodyPart);
                }
              } catch (Exception e) {
                Log.e(TAG, "Error parsing SMS part", e);
              }
            }

            if (sender_phone_number != null) {
              try {
                String body = fullBody.toString().trim();
                ArrayList<String> recipients = RecipientListItem.match(listItems, sender_phone_number, body);

                if (!recipients.isEmpty()) {
                  if (!body.isEmpty()) {
                    Log.i(TAG, "SMS received.\nfrom: " + sender_phone_number + "\nmessage: " + body);

                    String sender_contact_name = null;
                    if (PreferencesMgr.is_contact_name_enabled(context)) {
                      sender_contact_name = Contacts.getContactName(context, sender_phone_number);
                    }

                    SMSSender.forward(context, recipients, sender_phone_number, sender_contact_name, body);
                  }
                }
              }
              catch (Exception e) {
                Log.e(TAG, "Error forwarding SMS", e);
              }
            }
          } finally {
            pendingResult.finish();
          }
        }
      }).start();
    }
  }

  private final static SmsMessage[] get_SmsMessages(Bundle extras) {
    final Object[] pdus = (Object[])extras.get("pdus");
    if (pdus == null) {
      return new SmsMessage[0];
    }
    final String format = extras.getString("format", "3gpp");
    final SmsMessage[] messages = new SmsMessage[pdus.length];

    for (int i = 0; i < pdus.length; i++) {
      try {
        messages[i] = (Build.VERSION.SDK_INT >= 23)
          ? SmsMessage.createFromPdu((byte[])pdus[i], format)
          : SmsMessage.createFromPdu((byte[])pdus[i]);
      }
      catch (Exception e) {}
    }
    return messages;
  }
}
