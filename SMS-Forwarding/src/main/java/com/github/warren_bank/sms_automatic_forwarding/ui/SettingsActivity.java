package com.github.warren_bank.sms_automatic_forwarding.ui;

import com.github.warren_bank.sms_automatic_forwarding.R;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceActivity;
import android.preference.PreferenceFragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;

public final class SettingsActivity extends PreferenceActivity {
  public static Intent getStartIntent(Context context) {
    return new Intent(context, SettingsActivity.class);
  }

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_settings);

    getFragmentManager().beginTransaction().replace(R.id.settings_content, new SettingsFragment()).commit();
  }

  public static class SettingsFragment extends PreferenceFragment {
    @Override
    public void onCreate(final Bundle savedInstanceState) {
      super.onCreate(savedInstanceState);
      addPreferencesFromResource(R.xml.preferences);
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
      super.onActivityCreated(savedInstanceState);
      if (getView() != null) {
        ListView lv = (ListView) getView().findViewById(android.R.id.list);
        if (lv != null) {
          lv.setBackgroundResource(R.drawable.oneui_card_bg);
          lv.setDivider(new android.graphics.drawable.ColorDrawable(0xFF3A3A3C));
          lv.setDividerHeight(1);
          lv.setPadding(0, 16, 0, 16);
          lv.setClipToPadding(false);
        }
      }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
      View view = super.onCreateView(inflater, container, savedInstanceState);

      if (view != null)
        view.setFitsSystemWindows(true);

      return view;
    }
  }
}