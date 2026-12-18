package com.cosmos.candelabra.ui.preferences

import android.content.ActivityNotFoundException
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.doOnPreDraw
import androidx.core.view.updatePadding
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import com.cosmos.candelabra.R
import com.cosmos.candelabra.data.model.backup.Backup
import com.cosmos.candelabra.data.model.preferences.UiPreferences
import com.cosmos.candelabra.databinding.IncludeMainAppbarBinding
import com.cosmos.candelabra.util.extension.launchRepeat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.transition.MaterialFadeThrough
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@AndroidEntryPoint
class PreferencesFragment : PreferenceFragmentCompat() {

    private val viewModel: PreferencesViewModel by viewModels()

    private var nightModePreference: Preference? = null
    private var aboutPreference: Preference? = null

    private var importDialog: AlertDialog? = null

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE)
    ) { uri -> uri?.let { viewModel.exportData(it) } }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { viewModel.readBackup(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Theme doesn't reload properly when switching between light/dark mode
        // due to SplashScreen API.
        // Theme has to be set before starting the fragment as a workaround
        activity?.setTheme(R.style.Theme_Candelabra)

        super.onCreate(savedInstanceState)
        enterTransition = MaterialFadeThrough().apply {
            duration = resources.getInteger(R.integer.motion_duration_large).toLong()
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)
        initPreferences()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.fitsSystemWindows = true

        listView.apply {
            updatePadding(bottom = resources.getDimensionPixelSize(R.dimen.bottom_bar_clearance))
            clipToPadding = false
        }

        postponeEnterTransition()
        view.doOnPreDraw { startPostponedEnterTransition() }

        initToolbar()
        bindViewModel()
    }

    private fun initToolbar() {
        view?.findViewById<View>(R.id.app_bar)?.let {
            val toolbarBinding = IncludeMainAppbarBinding.bind(it)
            toolbarBinding.toolbar.title = getString(R.string.preferences_fragment_title)
        }
    }

    private fun bindViewModel() {
        viewModel.nightMode.observe(viewLifecycleOwner) {
            UiPreferences.NightMode.asIndex(it)?.let { index ->
                val nightModeArray = resources.getStringArray(R.array.pref_night_mode_labels)
                nightModePreference?.summary = nightModeArray.getOrNull(index)
            }
        }

        launchRepeat(Lifecycle.State.STARTED) {
            launch {
                viewModel.pendingBackup.collect { backup ->
                    if (backup != null) showImportDialog(backup)
                }
            }

            launch {
                viewModel.messages.collect { message ->
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun initPreferences() {
        nightModePreference = findPreference<Preference>(
            UiPreferences.PreferencesKeys.NIGHT_MODE.name
        )?.apply {
            setOnPreferenceClickListener {
                viewModel.nightMode.value?.let { mode ->
                    UiPreferences.NightMode.asIndex(mode)?.let { index ->
                        showNightModeDialog(index)
                    }
                }
                true
            }
        }

        findPreference<Preference>("export")?.setOnPreferenceClickListener {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
            launchPicker { exportLauncher.launch("candle-backup-$date.json") }
            true
        }

        findPreference<Preference>("import")?.setOnPreferenceClickListener {
            // Do not filter by type since JSON files are not recognized by all document providers
            launchPicker { importLauncher.launch(arrayOf("*/*")) }
            true
        }

        aboutPreference = findPreference<Preference>("about")?.apply {
            setOnPreferenceClickListener {
                openAbout()
                true
            }
        }
    }

    private fun launchPicker(launch: () -> Unit) {
        try {
            launch()
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.file_picker_error, Toast.LENGTH_LONG).show()
        }
    }

    private fun showImportDialog(backup: Backup) {
        if (importDialog?.isShowing == true) return

        val count = backup.quotes.size
        importDialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_import_title)
            .setMessage(resources.getQuantityString(R.plurals.dialog_import_message, count, count))
            .setPositiveButton(R.string.dialog_import_confirm) { _, _ -> viewModel.confirmImport() }
            .setNegativeButton(android.R.string.cancel) { _, _ -> viewModel.cancelImport() }
            .setOnCancelListener { viewModel.cancelImport() }
            .show()
    }

    private fun showNightModeDialog(checkedItem: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.dialog_night_mode_title)
            .setSingleChoiceItems(R.array.pref_night_mode_labels, checkedItem) { dialog, which ->
                UiPreferences.NightMode.asMode(which)?.let { mode ->
                    updateNightMode(mode)
                    dialog.dismiss()
                }
            }
            .show()
    }

    private fun updateNightMode(mode: Int) {
        AppCompatDelegate.setDefaultNightMode(mode)
        viewModel.setNightMode(mode)
    }

    private fun openAbout() {
        exitTransition = MaterialFadeThrough().apply {
            duration = resources.getInteger(R.integer.motion_duration_large).toLong()
        }
        findNavController().navigate(R.id.about)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // The dialog is shown again with the new view if the import is still pending
        importDialog?.dismiss()
        importDialog = null
    }

    companion object {
        private const val BACKUP_MIME_TYPE = "application/json"
    }
}
