package com.example.translationapp

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.translationapp.databinding.ActivityMainBinding
import com.example.translationapp.model.Language

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: TranslateViewModel by viewModels()

    private var isUpdatingSyncButtons = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupSpinners()
        setupButtons()
        setupTextInput()
        observeViewModel()
    }

    private fun setupSpinners() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            viewModel.availableLanguages
        )
        binding.sourceLangSelector.adapter = adapter
        binding.targetLangSelector.adapter = adapter

        val defaultSourceIndex = viewModel.availableLanguages.indexOfFirst { it.code == "en" }
            .takeIf { it >= 0 } ?: 0
        val defaultTargetIndex = viewModel.availableLanguages.indexOfFirst { it.code == "zh" }
            .takeIf { it >= 0 }
            ?: (viewModel.availableLanguages.indexOfFirst { it.code == "es" }.takeIf { it >= 0 } ?: 1)

        binding.sourceLangSelector.setSelection(defaultSourceIndex)
        binding.targetLangSelector.setSelection(defaultTargetIndex)

        binding.sourceLangSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                binding.targetText.text = getString(R.string.translate_progress)
                val selectedLang = adapter.getItem(position)
                viewModel.sourceLang.value = selectedLang
                updateSyncButtonStates()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                binding.targetText.text = ""
            }
        }

        binding.targetLangSelector.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                binding.targetText.text = getString(R.string.translate_progress)
                val selectedLang = adapter.getItem(position)
                viewModel.targetLang.value = selectedLang
                updateSyncButtonStates()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {
                binding.targetText.text = ""
            }
        }
    }

    private fun setupButtons() {
        binding.buttonSwitchLang.setOnClickListener {
            val targetText = binding.targetText.text.toString()
            val isTranslatingProgress = targetText == getString(R.string.translate_progress)

            binding.targetText.text = getString(R.string.translate_progress)

            val sourcePos = binding.sourceLangSelector.selectedItemPosition
            val targetPos = binding.targetLangSelector.selectedItemPosition

            binding.sourceLangSelector.setSelection(targetPos)
            binding.targetLangSelector.setSelection(sourcePos)

            if (!isTranslatingProgress && targetText.isNotBlank()) {
                binding.sourceText.setText(targetText)
                viewModel.sourceText.value = targetText
            }
        }

        binding.buttonSyncSource.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSyncButtons) return@setOnCheckedChangeListener
            val selectedLang = binding.sourceLangSelector.selectedItem as? Language ?: return@setOnCheckedChangeListener
            if (isChecked) {
                Toast.makeText(this, getString(R.string.downloading_model), Toast.LENGTH_SHORT).show()
                viewModel.downloadLanguage(selectedLang)
            } else {
                Toast.makeText(this, getString(R.string.deleting_model), Toast.LENGTH_SHORT).show()
                viewModel.deleteLanguage(selectedLang)
            }
        }

        binding.buttonSyncTarget.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSyncButtons) return@setOnCheckedChangeListener
            val selectedLang = binding.targetLangSelector.selectedItem as? Language ?: return@setOnCheckedChangeListener
            if (isChecked) {
                Toast.makeText(this, getString(R.string.downloading_model), Toast.LENGTH_SHORT).show()
                viewModel.downloadLanguage(selectedLang)
            } else {
                Toast.makeText(this, getString(R.string.deleting_model), Toast.LENGTH_SHORT).show()
                viewModel.deleteLanguage(selectedLang)
            }
        }
    }

    private fun setupTextInput() {
        binding.sourceText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val input = s?.toString() ?: ""
                if (input.isEmpty()) {
                    binding.targetText.text = ""
                } else {
                    binding.targetText.text = getString(R.string.translate_progress)
                }
                viewModel.sourceText.postValue(input)
            }
        })
    }

    private fun observeViewModel() {
        viewModel.translatedText.observe(this) { resultOrError ->
            if (resultOrError.error != null) {
                binding.sourceText.error = resultOrError.error.localizedMessage
                binding.targetText.text = resultOrError.error.localizedMessage ?: getString(R.string.unknown_error)
            } else {
                binding.sourceText.error = null
                binding.targetText.text = resultOrError.result
            }
        }

        viewModel.isTranslating.observe(this) { isTranslating ->
            binding.translationProgressBar.visibility = if (isTranslating == true) View.VISIBLE else View.GONE
        }

        viewModel.availableModels.observe(this) { downloadedModels ->
            val label = downloadedModels.joinToString(", ").ifEmpty { "無 (None)" }
            binding.downloadedModels.text = getString(R.string.downloaded_models_label, label)
            updateSyncButtonStates()
        }
    }

    private fun updateSyncButtonStates() {
        val downloadedModels = viewModel.availableModels.value
        val sourceLang = binding.sourceLangSelector.selectedItem as? Language
        val targetLang = binding.targetLangSelector.selectedItem as? Language

        isUpdatingSyncButtons = true
        sourceLang?.let {
            binding.buttonSyncSource.isChecked = !viewModel.requiresModelDownload(it, downloadedModels)
        }
        targetLang?.let {
            binding.buttonSyncTarget.isChecked = !viewModel.requiresModelDownload(it, downloadedModels)
        }
        isUpdatingSyncButtons = false
    }
}
