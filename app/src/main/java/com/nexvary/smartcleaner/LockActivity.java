package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class LockActivity extends Activity{
 @Override protected void attachBaseContext(android.content.Context base){
    super.attachBaseContext(UiPolish.localized(base));
 }
    private final java.util.concurrent.ExecutorService verifier=java.util.concurrent.Executors.newSingleThreadExecutor();
    private int attempt;
    private boolean resumed;
    @Override protected void onResume(){
        super.onResume();
        resumed=true;
    }
    @Override protected void onPause(){
        resumed=false;
        attempt++;
        if(!primary.isEnabled()){
            status.setText("");
            primary.setEnabled(true);
            forgot.setEnabled(true);
        }
        if(pin.length()>0)pin.setText("");
        if(confirm.length()>0)confirm.setText("");
        super.onPause();
    }
    @Override protected void onDestroy(){
        verifier.shutdownNow();
        super.onDestroy();
    }
    private void verify(String value, boolean recovery){
        if(!primary.isEnabled()||!resumed)return;
        int current=++attempt;
        primary.setEnabled(false);
        forgot.setEnabled(false);
        status.setText(R.string.working);
        verifier.execute(()->{
            int result=PasscodeStore.checkAttempt(this,value,recovery);
            runOnUiThread(()->{
                if(!resumed||current!=attempt||isDestroyed()||isFinishing())return;
                primary.setEnabled(true);
                forgot.setEnabled(true);
                status.setText("");
                pin.setText("");
                if(result>0)status.setText(getString(R.string.retry_seconds159,result));
                else if(result<0)status.setText(recovery?R.string.recovery_wrong:R.string.wrong_pin);
                else if(recovery)showNewPinDialog();
                else{
                    SessionGuard.unlocked=true;
                    openHome();
                }
            });
        });
    }
    private EditText pin;
    private EditText confirm;
    private TextView title;
    private TextView subtitle;
    private TextView status;
    private Button primary;
    private Button forgot;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN);
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        setContentView(R.layout.activity_lock);
        UiPolish.decorate(this);
        bindViews();
        renderState();
        // Password fields are single-line. Preserve their actual theme/font dimensions
        // without propagating wrap-content measurement on each edit.
        sizeField(pin);
        sizeField(confirm);
    }

    private void sizeField(EditText field) {
        field.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){
            @Override public void onLayoutChange(View v,int left,int top,int right,int bottom,
                    int oldLeft,int oldTop,int oldRight,int oldBottom){
                if(bottom<=top)return;
                v.removeOnLayoutChangeListener(this);
                v.getLayoutParams().height=bottom-top;
            }
        });
    }

    private void bindViews() {
        pin = findViewById(R.id.lockPin);
        confirm = findViewById(R.id.lockConfirm);
        pin.setSaveEnabled(false);
        confirm.setSaveEnabled(false);
        title = findViewById(R.id.lockTitle);
        subtitle = findViewById(R.id.lockSubtitle);
        status = findViewById(R.id.lockStatus);
        primary = findViewById(R.id.lockPrimary);
        forgot = findViewById(R.id.lockForgot);
        primary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { handlePrimary(); }
        });
        forgot.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showRecoveryDialog(); }
        });
    }

    private void renderState() {
        boolean configured = PasscodeStore.configured(this);
        confirm.setVisibility(configured ? View.GONE : View.VISIBLE);
        forgot.setVisibility(configured ? View.VISIBLE : View.GONE);
        title.setText(configured ? R.string.unlock_title : R.string.create_passcode);
        subtitle.setText(configured ? R.string.unlock_desc : R.string.create_passcode_desc);
        primary.setText(configured ? R.string.unlock : R.string.create_lock);
    }

    private boolean validPin(String value) {
        return value != null && value.matches("\\d{4,8}");
    }

    private void handlePrimary() {
        String value = pin.getText().toString();
        if (!validPin(value)) {
            status.setText(R.string.pin_rules);
            return;
        }

        if (PasscodeStore.configured(this)) {
            verify(value,false);
            return;
        }

        if (!value.equals(confirm.getText().toString())) {
            status.setText(R.string.pin_mismatch);
            return;
        }

        try {
            String recoveryCode = PasscodeStore.setup(this, value);
            // Only first-time enrollment gets the new default. An existing PIN
            // retains the 30-second policy until the user explicitly changes it.
            getSharedPreferences("nexvary_lock",MODE_PRIVATE).edit()
                    .putInt(SessionGuard.TIMEOUT,SessionGuard.NEW_SECONDS).apply();
            showRecoveryCode(recoveryCode);
        } catch (Exception error) {
            status.setText(R.string.lock_error);
        }
    }

    private void showRecoveryCode(String code) {
        TextView text = new TextView(this);
        text.setText(getString(R.string.two_lines,getString(R.string.recovery_code_message),code));
        text.setTextSize(20);
        text.setTextColor(getColor(R.color.white));
        text.setPadding(40, 32, 40, 32);
        text.setTextIsSelectable(true);

        new AlertDialog.Builder(this)
                .setTitle(R.string.recovery_code_title)
                .setView(text)
                .setCancelable(false)
                .setPositiveButton(R.string.saved_recovery, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        SessionGuard.unlocked = true;
                        openHome();
                    }
                })
                .show();
    }

    private void showRecoveryDialog() {
        final EditText recovery = new EditText(this);
        recovery.setHint(R.string.recovery_code_hint);
        recovery.setSingleLine(true);
        recovery.setSaveEnabled(false);
        recovery.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        recovery.setTextColor(getColor(R.color.white));
        recovery.setHintTextColor(0xFF8FA2B7);
        recovery.setPadding(24, 12, 24, 12);

        new AlertDialog.Builder(this)
                .setTitle(R.string.offline_recovery)
                .setMessage(R.string.recovery_enter_desc)
                .setView(recovery)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.verify, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        verify(recovery.getText().toString(),true);
                        recovery.setText("");
                    }
                })
                .show();
    }

    private void showNewPinDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(32, 16, 32, 8);

        final EditText newPin = new EditText(this);
        final EditText confirmPin = new EditText(this);
        newPin.setSaveEnabled(false);
        confirmPin.setSaveEnabled(false);
        newPin.setHint(R.string.new_pin);
        confirmPin.setHint(R.string.confirm_pin);
        newPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        confirmPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        box.addView(newPin);
        box.addView(confirmPin);

        new AlertDialog.Builder(this)
                .setTitle(R.string.reset_pin)
                .setView(box)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.save, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        String value = newPin.getText().toString();
                        if (!validPin(value) || !value.equals(confirmPin.getText().toString())) {
                            status.setText(R.string.pin_rules);
                            return;
                        }
                        try {
                            PasscodeStore.resetPin(LockActivity.this, value);
                            SessionGuard.unlocked = true;
                            openHome();
                        } catch (Exception error) {
                            status.setText(R.string.lock_error);
                        }
                    }
                })
                .show();
    }

    private void openHome() {
        Intent launch = getIntent();
        boolean coldStart = launch != null && Intent.ACTION_MAIN.equals(launch.getAction());
        if (coldStart) {
            Intent home = new Intent(this, AllInOneHubActivity.class);
            home.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        Toast.makeText(this, R.string.lock_back_disabled, Toast.LENGTH_SHORT).show();
    }
}
