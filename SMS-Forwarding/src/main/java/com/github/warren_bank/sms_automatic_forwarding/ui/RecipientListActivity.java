package com.github.warren_bank.sms_automatic_forwarding.ui;

import com.github.warren_bank.sms_automatic_forwarding.R;
import com.github.warren_bank.sms_automatic_forwarding.data_model.Preferences;
import com.github.warren_bank.sms_automatic_forwarding.data_model.RecipientListItem;
import com.github.warren_bank.sms_automatic_forwarding.security_model.OptionalRuntimePermissions;
import com.github.warren_bank.sms_automatic_forwarding.security_model.RuntimePermissions;

import android.app.Activity;
import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.Toast;
import java.util.ArrayList;

public class RecipientListActivity extends Activity {
  private Switch inputEnable;
  private ListView listView;
  private ImageButton btnSettings;
  private Button btnAddRule;

  private ArrayList<RecipientListItem>    listItems;
  private ArrayAdapter<RecipientListItem> listAdapter;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_recipient_list);

    inputEnable = (Switch) findViewById(R.id.input_enable);
    listView    = (ListView) findViewById(R.id.listview);
    btnSettings = (ImageButton) findViewById(R.id.btn_action_settings);
    btnAddRule  = (Button) findViewById(R.id.btn_action_add);

    View emptyView = findViewById(R.id.empty_view);
    listView.setEmptyView(emptyView);

    listItems   = Preferences.getRecipientListItems(RecipientListActivity.this);
    listAdapter = new ArrayAdapter<RecipientListItem>(RecipientListActivity.this, R.layout.item_recipient, listItems) {
      @Override
      public View getView(int position, View convertView, android.view.ViewGroup parent) {
        if (convertView == null) {
          convertView = getLayoutInflater().inflate(R.layout.item_recipient, parent, false);
        }
        RecipientListItem item = getItem(position);
        android.widget.TextView txtRecipient = (android.widget.TextView) convertView.findViewById(R.id.text_recipient);
        android.widget.TextView txtSender = (android.widget.TextView) convertView.findViewById(R.id.text_sender);
        
        txtRecipient.setText("To: " + item.recipient);

        String ruleText = "Sender: " + (item.sender == null || item.sender.isEmpty() ? "*" : item.sender);
        if (item.bodyMatch != null && !item.bodyMatch.isEmpty()) {
            ruleText += "\nBody: " + item.bodyMatch;
        }
        if (item.isRegex) {
            ruleText += "\n(Regex Matching Enabled)";
        }
        if (item.enableSchedule) {
            ruleText += String.format("\nSchedule: %02d:%02d - %02d:%02d", item.startHour, item.startMinute, item.endHour, item.endMinute);
        }
        txtSender.setText(ruleText);
        
        android.widget.ImageButton btnUp = (android.widget.ImageButton) convertView.findViewById(R.id.btn_move_up);
        android.widget.ImageButton btnDown = (android.widget.ImageButton) convertView.findViewById(R.id.btn_move_down);
        
        final int pos = position;
        btnUp.setVisibility(pos == 0 ? View.INVISIBLE : View.VISIBLE);
        btnDown.setVisibility(pos == getCount() - 1 ? View.INVISIBLE : View.VISIBLE);
        
        btnUp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                RecipientListItem current = listItems.remove(pos);
                listItems.add(pos - 1, current);
                Preferences.setRecipientListItems(RecipientListActivity.this, listItems);
                notifyDataSetChanged();
            }
        });
        
        btnDown.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                RecipientListItem current = listItems.remove(pos);
                listItems.add(pos + 1, current);
                Preferences.setRecipientListItems(RecipientListActivity.this, listItems);
                notifyDataSetChanged();
            }
        });
        
        return convertView;
      }
    };
    listView.setAdapter(listAdapter);

    listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
      @Override
      public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        showEditDialog(position);
      }
    });

    btnSettings.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        startActivity(SettingsActivity.getStartIntent(RecipientListActivity.this));
      }
    });

    btnAddRule.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        showEditDialog(-1);
      }
    });

    if (RuntimePermissions.isEnabled(RecipientListActivity.this)) {
      OptionalRuntimePermissions.requestPermissions(RecipientListActivity.this);

      inputEnable.setChecked(Preferences.isEnabled(RecipientListActivity.this));
      inputEnable.setEnabled(true);
      inputEnable.setClickable(true);

      inputEnable.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
          Preferences.setEnabled(RecipientListActivity.this, inputEnable.isChecked());
        }
      });
    }
    else {
      inputEnable.setChecked(false);
      inputEnable.setEnabled(false);
      inputEnable.setClickable(false);

      if (Preferences.isEnabled(RecipientListActivity.this)) {
        Preferences.setEnabled(RecipientListActivity.this, false);
      }
    }
  }

  private void showEditDialog(final int position) {
    final boolean isAdd = (position < 0);

    final RecipientListItem listItem = (isAdd)
      ? new RecipientListItem()
      : listItems.get(position)
    ;

    final Dialog dialog = new Dialog(RecipientListActivity.this);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    dialog.setContentView(R.layout.dialog_recipient_listitem);
    dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    
    // Set explicit margins to mimic a standard dialog floating card
    android.view.WindowManager.LayoutParams params = dialog.getWindow().getAttributes();
    params.width = android.view.ViewGroup.LayoutParams.MATCH_PARENT;
    params.height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
    dialog.getWindow().setAttributes(params);
    dialog.getWindow().getDecorView().setPadding(64, 0, 64, 0);

    final EditText inputRecipient = (EditText) dialog.findViewById(R.id.input_recipient);
    final EditText inputSender    = (EditText) dialog.findViewById(R.id.input_sender);
    final EditText inputBody      = (EditText) dialog.findViewById(R.id.input_body);
    final Switch inputRegex       = (Switch) dialog.findViewById(R.id.input_regex);

    final Switch inputSchedule = (Switch) dialog.findViewById(R.id.input_schedule);
    final android.widget.LinearLayout layoutSchedule = (android.widget.LinearLayout) dialog.findViewById(R.id.layout_schedule_details);
    final Button btnStart = (Button) dialog.findViewById(R.id.btn_start_time);
    final Button btnEnd = (Button) dialog.findViewById(R.id.btn_end_time);
    final android.widget.CheckBox[] chkDays = new android.widget.CheckBox[7];
    chkDays[0] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_sun);
    chkDays[1] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_mon);
    chkDays[2] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_tue);
    chkDays[3] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_wed);
    chkDays[4] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_thu);
    chkDays[5] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_fri);
    chkDays[6] = (android.widget.CheckBox) dialog.findViewById(R.id.chk_sat);

    final Button buttonDelete = (Button) dialog.findViewById(R.id.button_delete);
    final Button buttonSave   = (Button) dialog.findViewById(R.id.button_save);

    inputRecipient.setText(listItem.recipient);
    inputSender.setText((listItem.sender == null || listItem.sender.isEmpty()) ? "*" : listItem.sender);
    inputBody.setText(listItem.bodyMatch == null ? "" : listItem.bodyMatch);
    inputRegex.setChecked(listItem.isRegex);

    inputSchedule.setChecked(listItem.enableSchedule);
    layoutSchedule.setVisibility(listItem.enableSchedule ? View.VISIBLE : View.GONE);
    inputSchedule.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
        @Override
        public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
            layoutSchedule.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        }
    });

    final int[] times = {listItem.startHour, listItem.startMinute, listItem.endHour, listItem.endMinute};
    btnStart.setText(String.format("Start: %02d:%02d", times[0], times[1]));
    btnEnd.setText(String.format("End: %02d:%02d", times[2], times[3]));

    btnStart.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            new android.app.TimePickerDialog(RecipientListActivity.this, new android.app.TimePickerDialog.OnTimeSetListener() {
                @Override
                public void onTimeSet(android.widget.TimePicker view, int h, int m) {
                    times[0] = h; times[1] = m;
                    btnStart.setText(String.format("Start: %02d:%02d", h, m));
                }
            }, times[0], times[1], true).show();
        }
    });

    btnEnd.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            new android.app.TimePickerDialog(RecipientListActivity.this, new android.app.TimePickerDialog.OnTimeSetListener() {
                @Override
                public void onTimeSet(android.widget.TimePicker view, int h, int m) {
                    times[2] = h; times[3] = m;
                    btnEnd.setText(String.format("End: %02d:%02d", h, m));
                }
            }, times[2], times[3], true).show();
        }
    });

    if (listItem.activeDays != null && listItem.activeDays.length == 7) {
        for(int i=0; i<7; i++) chkDays[i].setChecked(listItem.activeDays[i]);
    }

    if (isAdd) {
      buttonDelete.setText(R.string.label_button_cancel);
    }

    buttonDelete.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (!isAdd) {
          listItems.remove(position);
          listAdapter.notifyDataSetChanged();
        }
        dialog.dismiss();
      }
    });

    buttonSave.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        final String new_recipient = inputRecipient.getText().toString().trim();

        String new_sender = inputSender.getText().toString().trim();
        if (new_sender.equals("")) {
          new_sender = "*";
        }

        String new_body = inputBody.getText().toString().trim();
        boolean new_regex = inputRegex.isChecked();

        if (new_recipient.equals("")) {
          Toast.makeText(RecipientListActivity.this, getResources().getString(R.string.error_missing_required_value), Toast.LENGTH_SHORT).show();
          return;
        }

        listItem.recipient = new_recipient;
        listItem.sender = new_sender;
        listItem.bodyMatch = new_body;
        listItem.isRegex = new_regex;

        listItem.enableSchedule = inputSchedule.isChecked();
        listItem.startHour = times[0]; listItem.startMinute = times[1];
        listItem.endHour = times[2]; listItem.endMinute = times[3];
        if (listItem.activeDays == null || listItem.activeDays.length != 7) listItem.activeDays = new boolean[7];
        for(int i=0; i<7; i++) listItem.activeDays[i] = chkDays[i].isChecked();

        if (isAdd) {
          if (!listItems.add(listItem)) {
            Toast.makeText(RecipientListActivity.this, getResources().getString(R.string.error_add_listitem), Toast.LENGTH_SHORT).show();
            return;
          }          
        }

        listAdapter.notifyDataSetChanged();
        dialog.dismiss();

        Preferences.setRecipientListItems(RecipientListActivity.this, listItems);
      }
    });

    dialog.show();
  }
}