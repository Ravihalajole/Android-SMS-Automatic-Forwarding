package com.github.warren_bank.sms_automatic_forwarding.data_model;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;

public final class RecipientListItem {
  public String recipient;
  public String sender;
  public String bodyMatch;
  public boolean isRegex;
  public boolean enableSchedule;
  public int startHour, startMinute, endHour, endMinute;
  public boolean[] activeDays;

  public RecipientListItem() {
    this.recipient = "";
    this.sender    = "";
    this.bodyMatch = "";
    this.isRegex   = false;
    this.enableSchedule = false;
    this.startHour = 0; this.startMinute = 0;
    this.endHour = 23; this.endMinute = 59;
    this.activeDays = new boolean[]{true, true, true, true, true, true, true};
  }

  public RecipientListItem(String recipient, String sender) {
    this.recipient = recipient;
    this.sender    = sender;
    this.bodyMatch = "";
    this.isRegex   = false;
    this.enableSchedule = false;
    this.startHour = 0; this.startMinute = 0;
    this.endHour = 23; this.endMinute = 59;
    this.activeDays = new boolean[]{true, true, true, true, true, true, true};
  }

  @Override
  public String toString() {
    return recipient;
  }

  // helpers

  public static ArrayList<RecipientListItem> fromJson(String json) {
    try {
      Gson gson = new Gson();
      ArrayList<RecipientListItem> arrayList = gson.fromJson(json, new TypeToken<ArrayList<RecipientListItem>>(){}.getType());
      return (arrayList != null) ? arrayList : new ArrayList<RecipientListItem>();
    } catch (Exception e) {
      return new ArrayList<RecipientListItem>();
    }
  }

  public static String toJson(ArrayList<RecipientListItem> arrayList) {
    String json = new Gson().toJson(arrayList);
    return json;
  }

  public static ArrayList<String> match(ArrayList<RecipientListItem> arrayList, String sender, String body) {
    ArrayList<String> allRecipients = new ArrayList<String>();
    RecipientListItem item;
    RecipientListItemCriteria criteria;

    for (int i=0; i < arrayList.size(); i++) {
      try {
        item = arrayList.get(i);

        if (item.enableSchedule && item.activeDays != null && item.activeDays.length == 7) {
            java.util.Calendar c = java.util.Calendar.getInstance();
            int dayOfWeek = c.get(java.util.Calendar.DAY_OF_WEEK) - 1;
            if (!item.activeDays[dayOfWeek]) continue;

            int currentMins = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE);
            int startMins = item.startHour * 60 + item.startMinute;
            int endMins = item.endHour * 60 + item.endMinute;

            if (startMins <= endMins) {
                if (currentMins < startMins || currentMins > endMins) continue;
            } else {
                if (currentMins < startMins && currentMins > endMins) continue;
            }
        }

        if (item.isRegex) {
          boolean senderMatches = true;
          if (item.sender != null && !item.sender.isEmpty() && !item.sender.equals("*")) {
            try { senderMatches = java.util.regex.Pattern.compile(item.sender).matcher(sender).find(); }
            catch(Exception e) { senderMatches = false; }
          }
          boolean bodyMatches = true;
          if (item.bodyMatch != null && !item.bodyMatch.isEmpty()) {
            try { bodyMatches = java.util.regex.Pattern.compile(item.bodyMatch).matcher(body).find(); }
            catch(Exception e) { bodyMatches = false; }
          }
          if (senderMatches && bodyMatches) {
             if (item.recipient != null) {
                 allRecipients.addAll(Arrays.asList(item.recipient.split("[,\\n]+")));
             }
          }
        } else {
          criteria = new RecipientListItemCriteria(item);
          ArrayList<String> tempRecipients = new ArrayList<String>();
          criteria.match(sender, tempRecipients);

          if (!tempRecipients.isEmpty()) {
            boolean bodyMatches = true;
            if (item.bodyMatch != null && !item.bodyMatch.isEmpty()) {
              bodyMatches = body.toLowerCase().contains(item.bodyMatch.toLowerCase());
            }
            if (bodyMatches) {
              allRecipients.addAll(tempRecipients);
            }
          }
        }
      }
      catch(Exception e) { continue; }
    }

    allRecipients = sanitizeMatches(sender, allRecipients);
    return allRecipients;
  }

  private static ArrayList<String> sanitizeMatches(String sender, ArrayList<String> allRecipients) {
    // remove duplicates from recipients list:
    HashSet<String> uniqueRecipients = new HashSet<String>(allRecipients);
    allRecipients = new ArrayList<String>(uniqueRecipients);

    // remove sender from recipients list:
    allRecipients.remove(sender);

    return allRecipients;
  }

  /*
   * ---------------------------------------------------------------------------
   * Parser that supports more advanced values in 'recipient' and 'sender' fields.
   * Fully backwards compatible with older single-value field values.
   *
   * 'recipient' field:
   *   - supports: comma-separated list of values
   *   - example:
   *       8001190000,8002290000,8003390000
   *
   * 'sender' field:
   *   - supports: <whitelist>!<blacklist>
   *   - where:
   *       * both <whitelist> and <blacklist> are a comma-separated list of values
   *       * <whitelist> is required
   *       * <blacklist> is optional
   *       * the character '!' denotes the start of <blacklist>
   *   - special case:
   *       * <whitelist> is '*'
   *         ..all other values in its comma-separated list are ignored
   *   - examples:
   *       8001190000,8002290000,8003390000
   *       *!8001190000,8002290000,8003390000
   *       0000!8001190000,8002290000,8003390000
   *       0000!90000
   * ---------------------------------------------------------------------------
   */

  private static class RecipientListItemCriteria {
    private String[] recipients;
    private String[] sender_whitelist;
    private String[] sender_blacklist;

    private static String[] splitCSV(String list) {
      return splitCSV(list, /* delimiter */ "[,\\n]+");
    }

    private static String[] splitCSV(String list, String delimiter) {
      return splitCSV(list, delimiter, /* limit */ 0);
    }

    private static String[] splitCSV(String list, String delimiter, int limit) {
      if (list == null) return null;

      String regex = "\\s*(?:" + delimiter + ")\\s*";
      return list.trim().split(regex, limit);
    }

    private static void sanitizeInput(String[] input, boolean allowGlobPattern) {
      if ((input == null) || (input.length == 0)) return;

      if (allowGlobPattern && (input.length == 1) && ("*".equals(input[0]))) return;

      for (int i=0; i < input.length; i++) {
        input[i] = sanitizeInput(input[i]);
      }
    }

    private static String sanitizeInput(String input) {
      if ((input == null) || input.isEmpty()) return "";

      String prefix = (input.charAt(0) == '+')
        ? "+"
        : "";

      // Expanded to allow typical email gateway characters (@, .) and alphanumeric sender underscores
      String numeric = input.replaceAll("[^A-Za-z0-9@._-]", "");

      return prefix + numeric;
    }

    public RecipientListItemCriteria(RecipientListItem item) {
      parseRecipient(item.recipient);
      parseSender(item.sender);

      sanitizeInput(this.recipients,       false);
      sanitizeInput(this.sender_whitelist, true);
      sanitizeInput(this.sender_blacklist, false);
    }

    private void parseRecipient(String recipient) {
      this.recipients = splitCSV(recipient);
    }

    private void parseSender(String sender) {
      String[] parts = splitCSV(sender, "[!/#]+|[\\n]{2,}", 2);

      if (parts == null)
        return;
      if (parts.length > 0) {
        String whitelist = parts[0];
        if (!whitelist.isEmpty()) {
          ArrayList<String> wl_list = new ArrayList<String>();
          String[] wl_array = splitCSV(whitelist);
          for (String wl_value : wl_array) {
            if (wl_value.isEmpty())
              continue;
            if (wl_value.equals("*")) {
              wl_list.clear();
              wl_list.add(wl_value);
              break;
            }
            wl_value = wl_value.replace("*", "");
            wl_list.add(wl_value);
          }
          this.sender_whitelist = wl_list.toArray(new String[0]);
        }
      }
      if (parts.length > 1) {
        String blacklist = parts[1];
        if (!blacklist.isEmpty()) {
          this.sender_blacklist = splitCSV(blacklist);
        }
      }
    }

    // mutates 'allRecipients' list
    private void match(String sender, ArrayList<String> allRecipients) {
      if ((this.recipients == null) || (this.sender_whitelist == null)) return;

      // is sender in blacklist?
      if (this.sender_blacklist != null) {
        for (String bl_value : this.sender_blacklist) {
          if (sender.endsWith(bl_value)) {
            return;
          }
        }
      }

      // is sender in whitelist?
      for (String wl_value : this.sender_whitelist) {
        if (wl_value.equals("*") || sender.endsWith(wl_value)) {
          allRecipients.addAll(
            Arrays.asList(this.recipients)
          );
          return;
        }
      }
    }
  }

}
