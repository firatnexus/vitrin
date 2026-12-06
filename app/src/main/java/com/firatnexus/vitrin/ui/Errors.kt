package com.firatnexus.vitrin.ui

import android.content.Context
import com.firatnexus.vitrin.R
import com.firatnexus.vitrin.install.FailReason
import com.firatnexus.vitrin.net.GhError
import com.firatnexus.vitrin.util.Format

fun ghErrorText(context: Context, e: GhError): String = when (e) {
    GhError.Unauthorized -> context.getString(R.string.error_unauthorized)
    GhError.Forbidden -> context.getString(R.string.error_forbidden)
    is GhError.RateLimited -> e.resetEpochSec?.let { context.getString(R.string.error_rate_limited_at, Format.clock(context, it)) }
        ?: context.getString(R.string.error_rate_limited)
    GhError.NotFound -> context.getString(R.string.error_not_found)
    GhError.Offline -> context.getString(R.string.error_offline)
    is GhError.Http -> context.getString(R.string.error_http, e.code)
    is GhError.Other -> context.getString(R.string.error_generic)
}

fun failText(context: Context, r: FailReason): String = when (r) {
    is FailReason.Network -> ghErrorText(context, r.error)
    FailReason.DigestMismatch -> context.getString(R.string.fail_digest)
    FailReason.InvalidApk -> context.getString(R.string.fail_invalid_apk)
    is FailReason.SignatureMismatch -> context.getString(R.string.sig_body)
    FailReason.Downgrade -> context.getString(R.string.fail_downgrade)
    FailReason.Storage -> context.getString(R.string.fail_storage)
    is FailReason.Installer -> context.getString(R.string.fail_installer, r.message ?: "—")
}
