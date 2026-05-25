# Architecture Overview

- **Project:** SMS-Forwarding
- **Core Strategy:** BroadcastReceiver intercepts `android.provider.Telephony.SMS_RECEIVED`. Matches criteria parsed in `RecipientListItem` against sender address, then invokes `SMSSender` to multi-part forward payload.
- **Data Layer:** Uses a custom `PREFS` filename for features/rules alongside default settings for application look and feel / formatting templates.