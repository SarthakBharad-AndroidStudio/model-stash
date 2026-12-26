package com.sarthak.modelstash.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.WorkInfo;

import com.google.android.gms.tasks.Tasks;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.sarthak.modelstash.R;
import com.sarthak.modelstash.account.AuthErrors;
import com.sarthak.modelstash.account.BackupPrefs;
import com.sarthak.modelstash.account.BackupRestore;
import com.sarthak.modelstash.account.BackupScheduler;
import com.sarthak.modelstash.account.CloudBackup;
import com.sarthak.modelstash.account.GoogleSignIn;
import com.sarthak.modelstash.data.AppDatabase;
import com.sarthak.modelstash.util.InsetsHelper;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Account and online backup, opened from the person icon in the home screen's toolbar.
 *
 * Three states, one group of views each:
 * - signed out: Continue with Google, or email + password (sign in / create account);
 * - email account not confirmed yet: "open the link we sent", resend;
 * - signed in: backup status, restore, sign out, delete account.
 *
 * After every sign-in the screen looks for an existing backup and offers to
 * restore it (see checkForBackup). Automatic backup only starts once that
 * question is answered.
 *
 * Firebase calls that block (Tasks.await) run on a single background thread;
 * their results come back with runOnUiThread.
 */
public class AccountActivity extends AppCompatActivity {

    /** Opened from the home screen's "your backup is waiting" message: show the restore offer at once. */
    public static final String EXTRA_CHECK_RESTORE = "check_restore";

    private static final String TAG = "Account";
    private static final int MIN_PASSWORD = 15;
    private static final int MAX_PASSWORD = 128;
    private static final long TIMEOUT = 45;

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private View root;
    private LinearProgressIndicator progress;
    private View groupSignedOut;
    private View groupVerify;
    private View groupSignedIn;
    private TextInputLayout fieldEmail;
    private TextInputLayout fieldPassword;
    private TextInputEditText inputEmail;
    private TextInputEditText inputPassword;
    private MaterialButton buttonEmail;
    private MaterialButton buttonSwitchMode;
    private TextView textVerify;
    private TextView textSignedInAs;
    private TextView textMethod;
    private TextView textBackupStatus;
    private View cardPaused;
    private TextView textPaused;
    private View buttonRetry;

    /** false = "Sign in", true = "Create account" */
    private boolean createMode;
    private boolean busy;
    @Nullable
    private List<WorkInfo> work;
    @Nullable
    private AlertDialog dialog;

    private final SharedPreferences.OnSharedPreferenceChangeListener prefsChanged =
            (prefs, key) -> renderBackupStatus();

    public static Intent intent(Context context, boolean checkRestore) {
        return new Intent(context, AccountActivity.class).putExtra(EXTRA_CHECK_RESTORE, checkRestore);
    }

    /** Signed in and confirmed, but the restore offer hasn't been answered on this phone. */
    public static boolean needsRestoreDecision(Context context) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified()
                && !BackupPrefs.forUser(context, user.getUid()).restoreDecided();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);
        root = findViewById(R.id.root);
        InsetsHelper.applySystemBars(root, true, true);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(R.string.account_title);
        }

        progress = findViewById(R.id.progress);
        groupSignedOut = findViewById(R.id.group_signed_out);
        groupVerify = findViewById(R.id.group_verify);
        groupSignedIn = findViewById(R.id.group_signed_in);
        fieldEmail = findViewById(R.id.field_email);
        fieldPassword = findViewById(R.id.field_password);
        inputEmail = findViewById(R.id.input_email);
        inputPassword = findViewById(R.id.input_password);
        buttonEmail = findViewById(R.id.button_email);
        buttonSwitchMode = findViewById(R.id.button_switch_mode);
        textVerify = findViewById(R.id.text_verify);
        textSignedInAs = findViewById(R.id.text_signed_in_as);
        textMethod = findViewById(R.id.text_method);
        textBackupStatus = findViewById(R.id.text_backup_status);
        cardPaused = findViewById(R.id.card_paused);
        textPaused = findViewById(R.id.text_paused);
        buttonRetry = findViewById(R.id.button_retry);

        findViewById(R.id.button_google).setOnClickListener(v -> signInWithGoogle());
        buttonEmail.setOnClickListener(v -> submitEmailForm());
        inputPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitEmailForm();
                return true;
            }
            return false;
        });
        buttonSwitchMode.setOnClickListener(v -> setCreateMode(!createMode));
        findViewById(R.id.button_forgot).setOnClickListener(v -> sendPasswordReset());

        findViewById(R.id.button_verified).setOnClickListener(v -> checkVerified(true));
        findViewById(R.id.button_resend).setOnClickListener(v -> resendVerification());
        findViewById(R.id.button_verify_sign_out).setOnClickListener(v -> signOut());

        findViewById(R.id.button_restore).setOnClickListener(v -> checkForBackup(true));
        findViewById(R.id.button_paused_restore).setOnClickListener(v -> checkForBackup(true));
        findViewById(R.id.button_paused_replace).setOnClickListener(v -> confirmReplace());
        buttonRetry.setOnClickListener(v -> BackupScheduler.requestNow(this, false));
        findViewById(R.id.button_sign_out).setOnClickListener(v -> confirmSignOut());
        findViewById(R.id.button_delete).setOnClickListener(v -> confirmDelete());

        BackupScheduler.status(this).observe(this, infos -> {
            work = infos;
            renderBackupStatus();
        });

        setCreateMode(false);
        render();
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_CHECK_RESTORE, false)) {
            checkForBackup(false);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        BackupPrefs.file(this).registerOnSharedPreferenceChangeListener(prefsChanged);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Back from the email app after tapping the confirmation link? Check quietly.
        FirebaseUser user = auth.getCurrentUser();
        if (user != null && !user.isEmailVerified() && !busy) {
            checkVerified(false);
        }
    }

    @Override
    protected void onStop() {
        BackupPrefs.file(this).unregisterOnSharedPreferenceChangeListener(prefsChanged);
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (dialog != null) {
            dialog.dismiss();
        }
        io.shutdown();
        super.onDestroy();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    // ---------------------------------------------------------------- state

    private void render() {
        FirebaseUser user = auth.getCurrentUser();
        boolean signedOut = user == null;
        boolean verifying = user != null && !user.isEmailVerified();
        groupSignedOut.setVisibility(signedOut ? View.VISIBLE : View.GONE);
        groupVerify.setVisibility(verifying ? View.VISIBLE : View.GONE);
        groupSignedIn.setVisibility(!signedOut && !verifying ? View.VISIBLE : View.GONE);
        if (verifying) {
            textVerify.setText(getString(R.string.account_verify_body, user.getEmail()));
        } else if (user != null) {
            textSignedInAs.setText(getString(R.string.account_signed_in_as, user.getEmail()));
            textMethod.setText(hasPassword(user) ? R.string.account_method_password : R.string.account_method_google);
            renderBackupStatus();
        }
    }

    private void renderBackupStatus() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || !user.isEmailVerified()) {
            return;
        }
        BackupPrefs prefs = BackupPrefs.forUser(this, user.getUid());
        cardPaused.setVisibility(View.GONE);
        buttonRetry.setVisibility(View.GONE);

        String state = prefs.state();
        if (!prefs.restoreDecided()) {
            textBackupStatus.setText(R.string.account_status_undecided);
        } else if (BackupPrefs.STATE_PAUSED_OTHER_PHONE.equals(state)) {
            textBackupStatus.setText(statusLine(prefs));
            String phone = prefs.otherDevice() != null
                    ? prefs.otherDevice() : getString(R.string.account_paused_other_phone_unknown);
            textPaused.setText(getString(R.string.account_paused_other_phone, phone, relative(prefs.otherAt())));
            cardPaused.setVisibility(View.VISIBLE);
        } else if (BackupPrefs.STATE_PAUSED_EMPTY.equals(state)) {
            textBackupStatus.setText(statusLine(prefs));
            textPaused.setText(R.string.account_paused_empty);
            cardPaused.setVisibility(View.VISIBLE);
        } else if (BackupPrefs.STATE_TOO_LARGE.equals(state)) {
            textBackupStatus.setText(R.string.account_status_too_large);
        } else if (BackupPrefs.STATE_FAILED.equals(state)) {
            textBackupStatus.setText(R.string.account_status_failed);
            buttonRetry.setVisibility(View.VISIBLE);
        } else if (isWork(WorkInfo.State.RUNNING)) {
            textBackupStatus.setText(R.string.account_status_running);
        } else if (isWork(WorkInfo.State.ENQUEUED) && prefs.lastBackupAt() == 0) {
            textBackupStatus.setText(R.string.account_status_pending);
        } else {
            textBackupStatus.setText(statusLine(prefs));
        }
    }

    private String statusLine(BackupPrefs prefs) {
        if (prefs.lastBackupAt() == 0) {
            return getString(R.string.account_status_never);
        }
        return getString(R.string.account_status_done, relative(prefs.lastBackupAt()), kits(prefs.lastCount()));
    }

    private boolean isWork(WorkInfo.State wanted) {
        if (work == null) {
            return false;
        }
        for (WorkInfo info : work) {
            if (info.getState() == wanted) {
                return true;
            }
        }
        return false;
    }

    private void setCreateMode(boolean create) {
        createMode = create;
        buttonEmail.setText(create ? R.string.account_create : R.string.account_sign_in);
        buttonSwitchMode.setText(create ? R.string.account_switch_to_sign_in : R.string.account_switch_to_create);
        fieldPassword.setHelperText(create ? getString(R.string.account_password_rules) : null);
        fieldPassword.setError(null);
        // Lets password managers offer to generate a new password, or fill the saved one.
        inputPassword.setAutofillHints(create ? "newPassword" : "password");
    }

    private void setBusy(boolean value) {
        busy = value;
        progress.setVisibility(value ? View.VISIBLE : View.INVISIBLE);
        setEnabledTree(groupSignedOut, !value);
        setEnabledTree(groupVerify, !value);
        setEnabledTree(groupSignedIn, !value);
    }

    private static void setEnabledTree(View view, boolean enabled) {
        if (view instanceof MaterialButton || view instanceof TextInputEditText) {
            view.setEnabled(enabled);
        }
        if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                setEnabledTree(group.getChildAt(i), enabled);
            }
        }
    }

    // ---------------------------------------------------------------- signing in

    private void signInWithGoogle() {
        setBusy(true);
        GoogleSignIn.start(this, new GoogleSignIn.Callback() {
            @Override
            public void onCredential(@NonNull AuthCredential credential) {
                auth.signInWithCredential(credential).addOnCompleteListener(AccountActivity.this, task -> {
                    setBusy(false);
                    if (task.isSuccessful()) {
                        afterSignIn();
                    } else {
                        showError(task.getException());
                    }
                });
            }

            @Override
            public void onCancelled() {
                setBusy(false);
            }

            @Override
            public void onError(int messageRes) {
                setBusy(false);
                showMessage(getString(messageRes));
            }
        });
    }

    private void submitEmailForm() {
        String email = text(inputEmail);
        String password = rawText(inputPassword);
        fieldEmail.setError(null);
        fieldPassword.setError(null);
        boolean ok = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            fieldEmail.setError(getString(R.string.account_error_email));
            ok = false;
        }
        if (password.isEmpty()) {
            fieldPassword.setError(getString(R.string.account_error_password_empty));
            ok = false;
        } else if (createMode && password.codePointCount(0, password.length()) < MIN_PASSWORD) {
            fieldPassword.setError(getString(R.string.account_error_password_short));
            ok = false;
        } else if (password.codePointCount(0, password.length()) > MAX_PASSWORD) {
            fieldPassword.setError(getString(R.string.account_error_password_long));
            ok = false;
        }
        if (!ok) {
            return;
        }
        setBusy(true);
        if (createMode) {
            auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
                if (!task.isSuccessful() || task.getResult().getUser() == null) {
                    setBusy(false);
                    showError(task.getException());
                    return;
                }
                inputPassword.setText(null);
                task.getResult().getUser().sendEmailVerification().addOnCompleteListener(this, sent -> {
                    setBusy(false);
                    if (!sent.isSuccessful()) {
                        showError(sent.getException()); // "Send the email again" is on the next screen
                    }
                    render();
                });
            });
        } else {
            auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
                setBusy(false);
                if (task.isSuccessful()) {
                    inputPassword.setText(null);
                    afterSignIn();
                } else {
                    showError(task.getException());
                }
            });
        }
    }

    private void sendPasswordReset() {
        String email = text(inputEmail);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            fieldEmail.setError(getString(R.string.reset_need_email));
            inputEmail.requestFocus();
            return;
        }
        setBusy(true);
        auth.sendPasswordResetEmail(email).addOnCompleteListener(this, task -> {
            setBusy(false);
            if (task.isSuccessful()) {
                showMessage(getString(R.string.reset_sent, email));
            } else {
                showError(task.getException());
            }
        });
    }

    /** Signed in: confirmed accounts go straight to the restore check. */
    private void afterSignIn() {
        render();
        FirebaseUser user = auth.getCurrentUser();
        if (user != null && user.isEmailVerified()) {
            checkForBackup(false);
        }
    }

    // ---------------------------------------------------------------- email confirmation

    /** Reloads the account to see whether the link was opened. loud = the user tapped the button. */
    private void checkVerified(boolean loud) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            render();
            return;
        }
        if (loud) {
            setBusy(true);
        }
        this.<Boolean>runInBackground(() -> {
            Tasks.await(user.reload(), TIMEOUT, TimeUnit.SECONDS);
            FirebaseUser fresh = auth.getCurrentUser();
            if (fresh != null && fresh.isEmailVerified()) {
                // The security rules read "email confirmed" from the sign-in token: get a new one.
                Tasks.await(fresh.getIdToken(true), TIMEOUT, TimeUnit.SECONDS);
                return true;
            }
            return false;
        }, verified -> {
            if (loud) {
                setBusy(false);
            }
            if (verified) {
                afterSignIn();
            } else if (loud) {
                showMessage(getString(R.string.account_verify_not_yet));
            }
        }, error -> {
            if (loud) {
                setBusy(false);
                showError(error);
            }
        });
    }

    private void resendVerification() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return;
        }
        setBusy(true);
        user.sendEmailVerification().addOnCompleteListener(this, task -> {
            setBusy(false);
            if (task.isSuccessful()) {
                showMessage(getString(R.string.account_verify_sent));
            } else {
                showError(task.getException());
            }
        });
    }

    // ---------------------------------------------------------------- restore

    /**
     * Looks for this account's backup. None: this phone's list becomes the backup.
     * Found: the restore offer. fromButton = the user asked, so the offer shows even
     * if they already answered it once.
     */
    private void checkForBackup(boolean fromButton) {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null || !user.isEmailVerified()) {
            return;
        }
        BackupPrefs prefs = BackupPrefs.forUser(this, user.getUid());
        if (prefs.restoreDecided() && !fromButton) {
            BackupScheduler.requestNow(this, false);
            return;
        }
        setBusy(true);
        this.<CloudBackup.Backup>runInBackground(() -> CloudBackup.fetch(user.getUid()), backup -> {
            setBusy(false);
            if (!backup.exists) {
                prefs.setRestoreDecided();
                BackupScheduler.requestNow(this, false);
                if (fromButton) {
                    showMessage(getString(R.string.restore_none));
                }
                renderBackupStatus();
                return;
            }
            showRestoreOffer(backup, prefs);
        }, this::showError);
    }

    private void showRestoreOffer(CloudBackup.Backup backup, BackupPrefs prefs) {
        String when = DateUtils.formatDateTime(this, backup.updatedAt,
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR | DateUtils.FORMAT_SHOW_TIME
                        | DateUtils.FORMAT_ABBREV_MONTH);
        String phone = backup.deviceName != null ? backup.deviceName : getString(R.string.account_paused_other_phone_unknown);
        dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.restore_title)
                .setMessage(getString(R.string.restore_body, kits(backup.kitCount), when, phone))
                .setCancelable(false)
                .setPositiveButton(R.string.restore_yes, (d, w) -> restore(backup, prefs))
                .setNegativeButton(R.string.restore_no, (d, w) -> confirmReplace())
                .setNeutralButton(R.string.restore_later, (d, w) -> renderBackupStatus())
                .show();
    }

    private void restore(CloudBackup.Backup backup, BackupPrefs prefs) {
        setBusy(true);
        this.<BackupRestore.Result>runInBackground(() -> BackupRestore.restore(getApplicationContext(), backup), result -> {
            setBusy(false);
            prefs.markRestored(backup.updatedAt);
            BackupScheduler.requestNow(this, false); // saves the merged list if it differs
            showMessage(result.skipped == 0
                    ? getString(R.string.restore_done, kits(result.added))
                    : getString(R.string.restore_done_skipped, kits(result.added), kits(result.skipped)));
            renderBackupStatus();
        }, this::showError);
    }

    /** "Don't restore" / "Use this phone's list": this phone's list replaces the backup, after a warning. */
    private void confirmReplace() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return;
        }
        setBusy(true);
        this.<int[]>runInBackground(() -> new int[]{
                CloudBackup.fetch(user.getUid()).kitCount,
                AppDatabase.get(getApplicationContext()).modelDao().getAllNow().size()
        }, counts -> {
            setBusy(false);
            dialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.restore_replace_title)
                    .setMessage(getString(R.string.restore_replace_body, kits(counts[0]), kits(counts[1])))
                    .setPositiveButton(R.string.restore_replace_yes, (d, w) -> {
                        BackupPrefs.forUser(this, user.getUid()).setRestoreDecided();
                        BackupScheduler.requestNow(this, true);
                        renderBackupStatus();
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }, this::showError);
    }

    // ---------------------------------------------------------------- sign out, delete

    private void confirmSignOut() {
        dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.sign_out_title)
                .setMessage(R.string.sign_out_body)
                .setPositiveButton(R.string.account_sign_out, (d, w) -> signOut())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void signOut() {
        BackupScheduler.cancelAll(this);
        auth.signOut();
        GoogleSignIn.clearState(this);
        BackupPrefs.clearAccount(this);
        setCreateMode(false);
        render();
    }

    private void confirmDelete() {
        dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_account_title)
                .setMessage(R.string.delete_account_body)
                .setPositiveButton(R.string.account_delete, (d, w) -> reauthenticateThenDelete())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Firebase only deletes an account right after a sign-in, and it's a good moment to be sure anyway. */
    private void reauthenticateThenDelete() {
        FirebaseUser user = auth.getCurrentUser();
        if (user == null) {
            return;
        }
        if (hasPassword(user) && user.getEmail() != null) {
            View view = getLayoutInflater().inflate(R.layout.dialog_password, null);
            TextInputEditText input = view.findViewById(R.id.input_password);
            dialog = new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.reauth_title)
                    .setView(view)
                    .setPositiveButton(R.string.reauth_confirm, (d, w) -> {
                        String password = rawText(input);
                        if (!password.isEmpty()) {
                            deleteAccount(user, EmailAuthProvider.getCredential(user.getEmail(), password));
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        } else {
            setBusy(true);
            GoogleSignIn.start(this, new GoogleSignIn.Callback() {
                @Override
                public void onCredential(@NonNull AuthCredential credential) {
                    setBusy(false);
                    deleteAccount(user, credential);
                }

                @Override
                public void onCancelled() {
                    setBusy(false);
                }

                @Override
                public void onError(int messageRes) {
                    setBusy(false);
                    showMessage(getString(messageRes));
                }
            });
        }
    }

    private void deleteAccount(FirebaseUser user, AuthCredential credential) {
        setBusy(true);
        BackupScheduler.cancelAll(this);
        this.<Boolean>runInBackground(() -> {
            Tasks.await(user.reauthenticate(credential), TIMEOUT, TimeUnit.SECONDS);
            CloudBackup.delete(user.getUid()); // first: afterwards the rules can't tell it's yours
            Tasks.await(user.delete(), TIMEOUT, TimeUnit.SECONDS);
            return true;
        }, done -> {
            setBusy(false);
            GoogleSignIn.clearState(this);
            BackupPrefs.clearAccount(this);
            setCreateMode(false);
            render();
            showMessage(getString(R.string.delete_account_done));
        }, error -> {
            setBusy(false);
            showError(error);
            render();
        });
    }

    // ---------------------------------------------------------------- helpers

    private static boolean hasPassword(FirebaseUser user) {
        for (UserInfo info : user.getProviderData()) {
            if (EmailAuthProvider.PROVIDER_ID.equals(info.getProviderId())) {
                return true;
            }
        }
        return false;
    }

    private String kits(int count) {
        return getResources().getQuantityString(R.plurals.account_kits, count, count);
    }

    private CharSequence relative(long time) {
        if (time <= 0) {
            return "";
        }
        return DateUtils.getRelativeTimeSpanString(time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
    }

    private static String text(TextInputEditText input) {
        Editable e = input.getText();
        return e == null ? "" : e.toString().trim().toLowerCase(Locale.ROOT);
    }

    /** Passwords are taken exactly as typed: spaces count. */
    private static String rawText(TextInputEditText input) {
        Editable e = input.getText();
        return e == null ? "" : e.toString();
    }

    private void showError(@Nullable Throwable error) {
        if (error != null) {
            Log.w(TAG, "Account action failed", error);
        }
        showMessage(getString(error == null ? R.string.account_error_generic : AuthErrors.message(error)));
    }

    private void showMessage(CharSequence message) {
        if (TextUtils.isEmpty(message)) {
            return;
        }
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show();
    }

    private interface Job<T> {
        T run() throws Exception;
    }

    private interface Done<T> {
        void accept(T value);
    }

    /** Runs job off the main thread; then onDone or onError on the main thread, unless the screen is gone. */
    private <T> void runInBackground(Job<T> job, Done<T> onDone, Done<Throwable> onError) {
        if (io.isShutdown()) {
            return;
        }
        io.execute(() -> {
            T value = null;
            Throwable failure = null;
            try {
                value = job.run();
            } catch (Exception e) {
                failure = e;
            }
            final T result = value;
            final Throwable error = failure;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (error == null) {
                    onDone.accept(result);
                } else {
                    onError.accept(error);
                }
            });
        });
    }
}
