package inc.`fun`.joyride

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.text.InputType
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView

/**
 * Native Android View card for "2. Pick a model".
 * Mirrors the Material dark surface without adding Jetpack Compose dependencies.
 */
internal class ModelPickerCard(
    context: Context,
    private val vault: KeyVault,
    private val onSelectionChanged: (ModelSelection) -> Unit,
) : LinearLayout(context) {

    private var current = vault.loadSelection()
    private val spinner = Spinner(context)
    private val consoleLink = TextView(context)
    private val endpointInput = EditText(context)
    private val modelInput = EditText(context)
    private val keyInput = EditText(context)
    private val keyStatus = TextView(context)
    private val saveButton = Button(context)
    private val removeButton = Button(context)

    init {
        orientation = VERTICAL
        val pad = dp(20)
        setPadding(pad, pad, pad, pad)
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#242529"))
            cornerRadius = dp(24).toFloat()
        }

        addView(TextView(context).apply {
            text = "2. Pick a model"
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(typeface, Typeface.BOLD)
        })

        val providers = ModelProvider.entries
        spinner.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            providers.map { it.label },
        )
        spinner.setSelection(providers.indexOf(current.provider))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val chosen = providers[position]
                if (chosen != current.provider) {
                    val savedModel = ModelSelection(
                        provider = chosen,
                        modelId = vault.loadSelection().takeIf { it.provider == chosen }?.modelId
                            ?: chosen.defaultModel,
                    )
                    current = savedModel
                    vault.saveSelection(current)
                    bindProvider()
                    onSelectionChanged(current)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        addView(spinner, marginTop(dp(12)))

        consoleLink.apply {
            setTextColor(Color.parseColor("#A1A1AA"))
            textSize = 13f
            setOnClickListener {
                val url = current.provider.consoleUrl
                if (url.isNotEmpty()) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                }
            }
        }
        addView(consoleLink, marginTop(dp(4)))

        addView(fieldLabel("Model id"), marginTop(dp(12)))
        modelInput.apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#71717A"))
            isSingleLine = true
        }
        addView(modelInput)

        addView(fieldLabel("Endpoint URL").also { it.tag = "endpoint_label" }, marginTop(dp(8)))
        endpointInput.apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#71717A"))
            hint = ModelProvider.LOCAL.defaultEndpoint
            isSingleLine = true
        }
        addView(endpointInput)

        addView(fieldLabel("API key").also { it.tag = "key_label" }, marginTop(dp(10)))
        keyInput.apply {
            setTextColor(Color.WHITE)
            setHintTextColor(Color.parseColor("#71717A"))
            hint = "Paste your key"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            isSingleLine = true
        }
        addView(keyInput)

        keyStatus.apply {
            setTextColor(Color.parseColor("#A1A1AA"))
            textSize = 13f
        }
        addView(keyStatus, marginTop(dp(6)))

        val buttonRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            saveButton.text = "Save"
            saveButton.setOnClickListener {
                val next = current.copy(
                    modelId = modelInput.text.toString().trim().ifEmpty { current.provider.defaultModel },
                    customEndpoint = endpointInput.text.toString().trim(),
                )
                val typedKey = keyInput.text.toString().trim()
                if (typedKey.isNotEmpty()) {
                    vault.saveKey(next.provider, typedKey)
                    keyInput.setText("")
                }
                current = next
                vault.saveSelection(current)
                bindKeyStatus()
                onSelectionChanged(current)
            }
            removeButton.text = "Remove key"
            removeButton.setOnClickListener {
                vault.removeKey(current.provider)
                bindKeyStatus()
            }
            addView(saveButton)
            addView(removeButton, LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply {
                marginStart = dp(8)
            })
        }
        addView(buttonRow, marginTop(dp(12)))

        addView(TextView(context).apply {
            text = "Keys are encrypted with a key kept in the Android Keystore and only ever sent to the provider they belong to."
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 12f
        }, marginTop(dp(12)))

        bindProvider()
    }

    private fun bindProvider() {
        val provider = current.provider
        consoleLink.text = provider.consoleLabel
        modelInput.setText(current.modelId)
        endpointInput.setText(current.customEndpoint.ifEmpty { if (provider == ModelProvider.LOCAL) provider.defaultEndpoint else "" })

        val showEndpoint = provider == ModelProvider.LOCAL
        findViewWithTag<View>("endpoint_label").visibility = if (showEndpoint) VISIBLE else GONE
        endpointInput.visibility = if (showEndpoint) VISIBLE else GONE

        val showKey = provider != ModelProvider.DEMO
        findViewWithTag<View>("key_label").visibility = if (showKey) VISIBLE else GONE
        keyInput.visibility = if (showKey) VISIBLE else GONE
        keyInput.hint = if (provider.requiresApiKey) "Paste your key" else provider.keyHint
        removeButton.visibility = if (showKey) VISIBLE else GONE
        bindKeyStatus()
    }

    private fun bindKeyStatus() {
        val provider = current.provider
        if (provider == ModelProvider.DEMO) {
            keyStatus.text = "Offline demo ready (no key required)"
            removeButton.isEnabled = false
            return
        }
        val suffix = vault.savedSuffix(provider)
        if (vault.hasKey(provider) && suffix != null) {
            keyStatus.text = "Key saved ✓ (ends ...$suffix)"
            removeButton.isEnabled = true
        } else {
            keyStatus.text = if (provider.requiresApiKey) "No key saved yet" else "Optional key not set"
            removeButton.isEnabled = false
        }
    }

    private fun fieldLabel(label: String) = TextView(context).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 13f
        setTypeface(typeface, Typeface.BOLD)
    }

    private fun marginTop(px: Int) = LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
        topMargin = px
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
