package com.sky.agent

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.text.InputType
import android.widget.*

class MainActivity : Activity() {
    private lateinit var task: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(this)
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 40, 40, 40) }
        fun field(hintText: String, value: String = "") = EditText(this).apply { hint = hintText; setText(value); box.addView(this) }
        fun button(label: String, action: () -> Unit) =
            box.addView(Button(this).apply { text = label; setOnClickListener { action() } })

        task = field("Kya karna hai?")
        button("🎤 Bolo") {
            val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            try { startActivityForResult(i, 1) } catch (e: Exception) { Brain.log("Voice input nahi mila") }
        }
        button("Start") { Cloud.start(this, store); Brain.start(store, task.text.toString()) }
        val log = TextView(this).also { box.addView(it) }
        Brain.log = { line -> runOnUiThread { log.append(line + "\n") } }
        button("Accessibility ON karo") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }

        val names = listOf("url", "model", "key", "fbProject", "fbApp", "fbKey")
        val hints = listOf("API base URL", "Model name", "API key", "Firebase project ID", "Firebase app ID", "Firebase web API key")
        val inputs = names.mapIndexed { i, n -> field(hints[i], store.get(n)) }
        inputs[2].inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        if (inputs[0].text.isEmpty()) inputs[0].setText("https://api.openai.com/v1")
        button("Settings save karo") {
            names.forEachIndexed { i, n -> store.set(n, inputs[i].text.toString().trim()) }
            Cloud.start(this, store)
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        }
        setContentView(ScrollView(this).apply { fitsSystemWindows = true; addView(box) })
        Cloud.start(this, store)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { task.setText(it) }
    }
}
