package com.sarthak.modelstash.account;

import androidx.annotation.StringRes;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.sarthak.modelstash.R;

/**
 * Turns a Firebase error into one sentence for the user. Never shows Firebase's
 * own English message (it can contain internal codes).
 *
 * With Firebase's "email enumeration protection" (on by default for new projects)
 * a wrong password and an unknown email give the same error, so the app can't
 * tell anyone which addresses have accounts — and neither does its message.
 */
public final class AuthErrors {

    private AuthErrors() {
    }

    @StringRes
    public static int message(Throwable error) {
        Throwable e = unwrap(error);
        if (e instanceof FirebaseNetworkException) {
            return R.string.account_error_network;
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return R.string.account_error_too_many;
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return R.string.account_error_weak_password;
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return R.string.account_error_email_in_use;
        }
        if (e instanceof FirebaseAuthRecentLoginRequiredException) {
            return R.string.account_error_reauth;
        }
        if (e instanceof FirebaseAuthInvalidUserException) {
            return R.string.account_error_disabled;
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return R.string.account_error_credentials;
        }
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
            if (code == FirebaseFirestoreException.Code.UNAVAILABLE
                    || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) {
                return R.string.account_error_network;
            }
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return R.string.account_error_denied;
            }
        }
        if (e instanceof java.util.concurrent.TimeoutException) {
            return R.string.account_error_network;
        }
        return R.string.account_error_generic;
    }

    /** Tasks.await wraps the real error in an ExecutionException. */
    static Throwable unwrap(Throwable error) {
        Throwable e = error;
        while (e instanceof java.util.concurrent.ExecutionException && e.getCause() != null) {
            e = e.getCause();
        }
        return e;
    }
}
