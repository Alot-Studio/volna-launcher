package studio.alot.volna.launcher.core

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import studio.alot.volna.launcher.R

/**
 * Indestructible fallback recovery & diagnostics screen running in its own `:safe` OS process.
 * Deliberately built with 100% pure Android Views (zero Compose, zero custom shaders, zero user config reads
 * on the UI render path) so nothing that crashed [HomeActivity] can ever take Safe Mode down — while looking
 * clean and modern, displaying the last crash reason, and allowing 1-tap `.txt` diagnostics export/sharing!
 */
class SafeModeActivity : Activity() {

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    private fun roundedBg(
        fillHex: Int,
        strokeHex: Int = 0,
        radiusDp: Float = 14f,
        strokeDp: Float = 1f,
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(fillHex)
        if (strokeHex != 0) {
            setStroke(dp(strokeDp).coerceAtLeast(1), strokeHex)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgDeep = Color.parseColor("#0B101D")
        val cardFill = Color.parseColor("#141D30")
        val cardStroke = Color.parseColor("#263554")
        val primaryBlue = Color.parseColor("#3186FF")
        val primaryBlueStroke = Color.parseColor("#6BB0FF")
        val tonalFill = Color.parseColor("#1B263D")
        val tonalStroke = Color.parseColor("#314366")
        val textPrimary = Color.parseColor("#F1F5FF")
        val textMuted = Color.parseColor("#9AA8C7")
        val warnAmberBg = Color.parseColor("#231C12")
        val warnAmberStroke = Color.parseColor("#6E4F1D")
        val warnAmberText = Color.parseColor("#F7C97E")

        window?.decorView?.setBackgroundColor(bgDeep)
        @Suppress("DEPRECATION")
        runCatching {
            window?.statusBarColor = bgDeep
            window?.navigationBarColor = bgDeep
        }

        val padH = dp(18f)
        val padV = dp(20f)

        val rootList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padH, padV, padH, padV)
        }

        // 1. Header & Explanation
        rootList.addView(
            TextView(this).apply {
                text = getString(R.string.safe_mode_title)
                setTextColor(textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 25f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                tag = "safe-mode"
            },
        )
        rootList.addView(
            TextView(this).apply {
                text = getString(R.string.safe_mode_text)
                setTextColor(textMuted)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setLineSpacing(0f, 1.18f)
                setPadding(0, dp(8f), 0, dp(14f))
            },
        )

        // 2. Last Crash Preview Box (when available)
        val crashPreview = CrashGuard.readLatestCrashPreview(this)
        if (!crashPreview.isNullOrBlank()) {
            val previewBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = roundedBg(warnAmberBg, warnAmberStroke, radiusDp = 14f)
                setPadding(dp(13f), dp(10f), dp(13f), dp(10f))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(12f) }
            }
            previewBox.addView(
                TextView(this).apply {
                    text = getString(R.string.diag_last_crash_label)
                    setTextColor(warnAmberText)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    typeface = Typeface.DEFAULT_BOLD
                },
            )
            previewBox.addView(
                TextView(this).apply {
                    text = crashPreview
                    setTextColor(textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.MONOSPACE
                    maxLines = 6
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, dp(4f), 0, 0)
                },
            )
            rootList.addView(previewBox)
        }

        // 3. Recovery & .TXT Diagnostics Card
        val controlCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundedBg(cardFill, cardStroke, radiusDp = 18f)
            setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(16f) }
        }

        controlCard.addView(
            styledActionButton(
                label = getString(R.string.safe_mode_try_again),
                fillColor = primaryBlue,
                strokeColor = primaryBlueStroke,
                textColor = Color.WHITE,
                bold = true,
                bottomMarginDp = 8f,
            ) {
                CrashGuard.clear(this)
                startActivity(Intent(this, HomeActivity::class.java))
                finish()
            },
        )

        // Two-column Diagnostics .TXT Export & Share row
        val diagRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT,
            ).apply { bottomMargin = dp(8f) }
        }
        diagRow.addView(
            styledActionButton(
                label = getString(R.string.diag_save_txt_btn),
                fillColor = tonalFill,
                strokeColor = primaryBlueStroke,
                textColor = textPrimary,
                bold = true,
                bottomMarginDp = 0f,
            ) {
                startSaveDiagnosticsDocument()
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = dp(4f)
                }
            },
        )
        diagRow.addView(
            styledActionButton(
                label = getString(R.string.diag_share_txt_btn),
                fillColor = tonalFill,
                strokeColor = tonalStroke,
                textColor = textPrimary,
                bold = false,
                bottomMarginDp = 0f,
            ) {
                VolnaDiagnosticsExporter.shareDiagnosticsTxt(this)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    leftMargin = dp(4f)
                }
            },
        )
        controlCard.addView(diagRow)

        controlCard.addView(
            styledActionButton(
                label = getString(R.string.safe_mode_settings),
                fillColor = tonalFill,
                strokeColor = tonalStroke,
                textColor = textMuted,
                bold = false,
                bottomMarginDp = 0f,
            ) {
                runCatching { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) }
            },
        )
        rootList.addView(controlCard)

        // 4. Quick Filter Search Box + Clean Emergency App List
        val launcherApps = getSystemService(LauncherApps::class.java)
        val installedApps: List<LauncherActivityInfo> = runCatching {
            launcherApps?.profiles
                ?.flatMap { launcherApps.getActivityList(null, it) }
                ?.filter { it.applicationInfo.packageName != packageName }
                ?.sortedBy { it.label.toString().lowercase() }
                .orEmpty()
        }.getOrDefault(emptyList())

        val appsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        if (installedApps.size > 6) {
            val searchField = EditText(this).apply {
                hint = getString(R.string.safe_mode_search_hint)
                setHintTextColor(textMuted)
                setTextColor(textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                isSingleLine = true
                background = roundedBg(cardFill, cardStroke, radiusDp = 13f)
                setPadding(dp(14f), dp(11f), dp(14f), dp(11f))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = dp(10f) }
            }
            rootList.addView(searchField)

            val appViews = installedApps.map { app ->
                val label = app.label.toString()
                val rowView = styledActionButton(
                    label = label,
                    fillColor = cardFill,
                    strokeColor = cardStroke,
                    textColor = textPrimary,
                    bold = false,
                    bottomMarginDp = 6f,
                    alignStart = true,
                ) {
                    runCatching { launcherApps?.startMainActivity(app.componentName, app.user, null, null) }
                }
                appsContainer.addView(rowView)
                label.lowercase() to rowView
            }

            searchField.addTextChangedListener(
                object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
                    override fun afterTextChanged(s: Editable?) {
                        val q = s?.toString()?.trim()?.lowercase().orEmpty()
                        for ((lowLabel, view) in appViews) {
                            view.visibility = if (q.isEmpty() || lowLabel.contains(q)) View.VISIBLE else View.GONE
                        }
                    }
                },
            )
        } else {
            installedApps.forEach { app ->
                appsContainer.addView(
                    styledActionButton(
                        label = app.label.toString(),
                        fillColor = cardFill,
                        strokeColor = cardStroke,
                        textColor = textPrimary,
                        bold = false,
                        bottomMarginDp = 6f,
                        alignStart = true,
                    ) {
                        runCatching { launcherApps?.startMainActivity(app.componentName, app.user, null, null) }
                    },
                )
            }
        }

        rootList.addView(appsContainer)

        setContentView(
            ScrollView(this).apply {
                setBackgroundColor(bgDeep)
                fitsSystemWindows = true
                addView(rootList)
            },
        )
    }

    @Suppress("DEPRECATION")
    private fun startSaveDiagnosticsDocument() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, VolnaDiagnosticsExporter.suggestedFileName())
        }
        runCatching {
            startActivityForResult(intent, REQ_SAVE_DIAGNOSTICS_TXT)
        }.onFailure {
            VolnaDiagnosticsExporter.shareDiagnosticsTxt(this)
        }
    }

    @Deprecated("Plain android.app.Activity in :safe process uses startActivityForResult for zero AndroidX dependency.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_SAVE_DIAGNOSTICS_TXT && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            val ok = VolnaDiagnosticsExporter.writeReportToUri(this, uri)
            Toast.makeText(
                this,
                if (ok) R.string.diag_saved_toast else R.string.diag_failed_toast,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    private fun styledActionButton(
        label: String,
        fillColor: Int,
        strokeColor: Int,
        textColor: Int,
        bold: Boolean,
        bottomMarginDp: Float,
        alignStart: Boolean = false,
        onClick: () -> Unit,
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.2f)
        typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.BOLD) else Typeface.DEFAULT
        gravity = if (alignStart) (Gravity.START or Gravity.CENTER_VERTICAL) else Gravity.CENTER
        background = roundedBg(fillColor, strokeColor, radiusDp = 13f)
        isClickable = true
        isFocusable = true
        setPadding(dp(14f), dp(12f), dp(14f), dp(12f))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply {
            if (bottomMarginDp > 0f) bottomMargin = dp(bottomMarginDp)
        }
        setOnClickListener { onClick() }
    }

    @Deprecated("The home screen stays open: Back has nowhere to go.")
    override fun onBackPressed() {}

    companion object {
        private const val REQ_SAVE_DIAGNOSTICS_TXT = 4801
    }
}
