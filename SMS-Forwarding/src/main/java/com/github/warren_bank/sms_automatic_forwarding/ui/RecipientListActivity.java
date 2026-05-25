package com.github.warren_bank.sms_automatic_forwarding.ui;

import com.github.warren_bank.sms_automatic_forwarding.R;
import com.github.warren_bank.sms_automatic_forwarding.data_model.Preferences;
import com.github.warren_bank.sms_automatic_forwarding.data_model.RecipientListItem;
import com.github.warren_bank.sms_automatic_forwarding.security_model.OptionalRuntimePermissions;
import com.github.warren_bank.sms_automatic_forwarding.security_model.RuntimePermissions;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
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
  private static final int REQUEST_PICK_CONTACT = 1001;

  private Switch inputEnable;
  private ListView listView;
  private ImageButton btnSettings;
  private Button btnAddRule;

  private ArrayList<RecipientListItem>    listItems;
  private ArrayAdapter<RecipientListItem> listAdapter;

  private EditText currentRecipientInput;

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

    inputEnable.setEnabled(true);
    inputEnable.setClickable(true);

    if (RuntimePermissions.isEnabled(RecipientListActivity.this)) {
      OptionalRuntimePermissions.requestPermissions(RecipientListActivity.this);
      inputEnable.setChecked(Preferences.isEnabled(RecipientListActivity.this));
    } else {
      inputEnable.setChecked(false);
      if (Preferences.isEnabled(RecipientListActivity.this)) {
        Preferences.setEnabled(RecipientListActivity.this, false);
      }
    }

    inputEnable.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (inputEnable.isChecked()) {
          if (RuntimePermissions.isEnabled(RecipientListActivity.this)) {
            Preferences.setEnabled(RecipientListActivity.this, true);
          } else {
            inputEnable.setChecked(false);
          }
        } else {
          Preferences.setEnabled(RecipientListActivity.this, false);
        }
      }
    });
  }

  @Override
  public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
    super.onRequestPermissionsResult(requestCode, permissions, grantResults);
    RuntimePermissions.onRequestPermissionsResult(this, requestCode, permissions, grantResults);
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (requestCode == REQUEST_PICK_CONTACT && resultCode == Activity.RESULT_OK && data != null) {
      try {
        android.net.Uri contactUri = data.getData();
        String[] projection = new String[]{android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER};
        android.database.Cursor cursor = getContentResolver().query(contactUri, projection, null, null, null);
        if (cursor != null) {
          if (cursor.moveToFirst()) {
            int numberIndex = cursor.getColumnIndex(android.provider.ContactsContract.CommonDataKinds.Phone.NUMBER);
            String number = cursor.getString(numberIndex);
            if (number != null && currentRecipientInput != null) {
              number = number.replaceAll("[^0-9+]", "");
              String currentText = currentRecipientInput.getText().toString().trim();
              if (currentText.isEmpty()) {
                currentRecipientInput.setText(number);
              } else {
                currentRecipientInput.setText(currentText + "," + number);
              }
              currentRecipientInput.setSelection(currentRecipientInput.getText().length());
            }
          }
          cursor.close();
        }
      } catch (SecurityException se) {
        Toast.makeText(this, "Missing Contacts permission", Toast.LENGTH_LONG).show();
      } catch (Exception e) {
        e.printStackTrace();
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
    final ImageButton btnPickContact = (ImageButton) dialog.findViewById(R.id.btn_pick_contact);
    final EditText inputSender    = (EditText) dialog.findViewById(R.id.input_sender);

    currentRecipientInput = inputRecipient;
    final EditText inputBody      = (EditText) dialog.findViewById(R.id.input_body);
    final Switch inputRegex       = (Switch) dialog.findViewById(R.id.input_regex);
    final ImageButton btnRegexHelp = (ImageButton) dialog.findViewById(R.id.btn_regex_help);

    final Button buttonDelete = (Button) dialog.findViewById(R.id.button_delete);
    final Button buttonSave   = (Button) dialog.findViewById(R.id.button_save);

    inputRecipient.setText(listItem.recipient);

    btnPickContact.setVisibility(View.VISIBLE);
    btnPickContact.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            try {
                Intent intent = new Intent(Intent.ACTION_PICK, android.provider.ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
                startActivityForResult(intent, REQUEST_PICK_CONTACT);
            } catch (Exception e) {
                Toast.makeText(RecipientListActivity.this, "Cannot open contacts", Toast.LENGTH_SHORT).show();
            }
        }
    });

    inputSender.setText((listItem.sender == null || listItem.sender.isEmpty()) ? "*" : listItem.sender);
    inputBody.setText(listItem.bodyMatch == null ? "" : listItem.bodyMatch);
    inputRegex.setChecked(listItem.isRegex);

    btnRegexHelp.setOnClickListener(new View.OnClickListener() {
        @Override
        public void onClick(View v) {
            new android.app.AlertDialog.Builder(RecipientListActivity.this)
                .setTitle("Regular Expressions")
                .setMessage("When enabled, Regex is evaluated against BOTH the Sender and Message Body fields.\n\nExamples:\n• Sender: ^\\+1.* (Starts with +1)\n• Sender: .*1234$ (Ends with 1234)\n• Body: (?i).*urgent.* (Contains 'urgent', case-insensitive)")
                .setPositiveButton(android.R.string.ok, null)
                .show();
        }
    });

    if (isAdd) {
      buttonDelete.setText(R.string.label_button_cancel);
    }

    buttonDelete.setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (!isAdd) {
          listItems.remove(position);
          listAdapter.notifyDataSetChanged();
          Preferences.setRecipientListItems(RecipientListActivity.this, listItems);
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