package org.schabi.newpipe.settings;

import android.content.SharedPreferences;
import android.content.res.Resources;
import android.os.Bundle;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.preference.ListPreference;

import com.google.android.material.snackbar.Snackbar;

import org.schabi.newpipe.R;
import org.schabi.newpipe.util.ListHelper;
import org.schabi.newpipe.util.PermissionHelper;

import java.util.LinkedList;
import java.util.List;

public class VideoAudioSettingsFragment extends BasePreferenceFragment {
    private SharedPreferences.OnSharedPreferenceChangeListener listener;

    @Override
    public void onCreatePreferences(final Bundle savedInstanceState, final String rootKey) {
        addPreferencesFromResourceRegistry();

        updateSeekOptions();
        updateResolutionOptions();
        setupHardwareMediaButtonOptions();
        setupResumeRewindOptions();
        listener = (sharedPreferences, key) -> {

            // on M and above, if user chooses to minimise to popup player on exit
            // and the app doesn't have display over other apps permission,
            // show a snackbar to let the user give permission
            if (getString(R.string.minimize_on_exit_key).equals(key)) {
                final String newSetting = sharedPreferences.getString(key, null);
                if (newSetting != null
                        && newSetting.equals(getString(R.string.minimize_on_exit_popup_key))
                        && !Settings.canDrawOverlays(getContext())) {

                    Snackbar.make(getListView(), R.string.permission_display_over_apps,
                            Snackbar.LENGTH_INDEFINITE)
                            .setAction(R.string.settings, view ->
                                    PermissionHelper.checkSystemAlertWindowPermission(getContext()))
                            .show();

                }
            } else if (getString(R.string.use_inexact_seek_key).equals(key)) {
                updateSeekOptions();
            } else if (getString(R.string.show_higher_resolutions_key).equals(key)) {
                updateResolutionOptions();
            }
        };
    }

    /**
     * Update default resolution, default popup resolution & mobile data resolution options.
     * <br />
     * Show high resolutions when "Show higher resolution" option is enabled.
     * Set default resolution to "best resolution" when "Show higher resolution" option
     * is disabled.
     */
    private void updateResolutionOptions() {
        final Resources resources = getResources();
        final boolean showHigherResolutions =  getPreferenceManager().getSharedPreferences()
                .getBoolean(resources.getString(R.string.show_higher_resolutions_key), false);

        // get sorted resolution lists
        final List<String> resolutionListDescriptions = ListHelper.getSortedResolutionList(
                resources,
                R.array.resolution_list_description,
                R.array.high_resolution_list_descriptions,
                showHigherResolutions);
        final List<String> resolutionListValues = ListHelper.getSortedResolutionList(
                resources,
                R.array.resolution_list_values,
                R.array.high_resolution_list_values,
                showHigherResolutions);
        final List<String> limitDataUsageResolutionValues = ListHelper.getSortedResolutionList(
                resources,
                R.array.limit_data_usage_values_list,
                R.array.high_resolution_limit_data_usage_values_list,
                showHigherResolutions);
        final List<String> limitDataUsageResolutionDescriptions = ListHelper
                .getSortedResolutionList(resources,
                R.array.limit_data_usage_description_list,
                R.array.high_resolution_list_descriptions,
                showHigherResolutions);

        // get resolution preferences
        final ListPreference defaultResolution = requirePreference(
                R.string.default_resolution_key);
        final ListPreference defaultPopupResolution = requirePreference(
                R.string.default_popup_resolution_key);
        final ListPreference mobileDataResolution = requirePreference(
                R.string.limit_mobile_data_usage_key);

        // update resolution preferences with new resolutions, entries & values for each
        defaultResolution.setEntries(resolutionListDescriptions.toArray(new String[0]));
        defaultResolution.setEntryValues(resolutionListValues.toArray(new String[0]));
        defaultPopupResolution.setEntries(resolutionListDescriptions.toArray(new String[0]));
        defaultPopupResolution.setEntryValues(resolutionListValues.toArray(new String[0]));
        mobileDataResolution.setEntries(
                limitDataUsageResolutionDescriptions.toArray(new String[0]));
        mobileDataResolution.setEntryValues(limitDataUsageResolutionValues.toArray(new String[0]));

        // if "Show higher resolution" option is disabled,
        // set default resolution to "best resolution"
        if (!showHigherResolutions) {
            if (ListHelper.isHighResolutionSelected(defaultResolution.getValue(),
                    R.array.high_resolution_list_values,
                    resources)) {
                defaultResolution.setValueIndex(0);
            }
            if (ListHelper.isHighResolutionSelected(defaultPopupResolution.getValue(),
                    R.array.high_resolution_list_values,
                    resources)) {
                defaultPopupResolution.setValueIndex(0);
            }
            if (ListHelper.isHighResolutionSelected(mobileDataResolution.getValue(),
                    R.array.high_resolution_limit_data_usage_values_list,
                    resources)) {
                mobileDataResolution.setValueIndex(0);
            }
        }
    }

    /**
     * Update fast-forward/-rewind seek duration options
     * according to language and inexact seek setting.
     * Exoplayer can't seek 5 seconds in audio when using inexact seek.
     */
    private void updateSeekOptions() {
        // initializing R.array.seek_duration_description to display the translation of seconds
        final Resources res = getResources();
        final String[] durationsValues = res.getStringArray(R.array.seek_duration_value);
        final List<String> displayedDurationValues = new LinkedList<>();
        final List<String> displayedDescriptionValues = new LinkedList<>();
        int currentDurationValue;
        final boolean inexactSeek = getPreferenceManager().getSharedPreferences()
                .getBoolean(res.getString(R.string.use_inexact_seek_key), false);

        for (final String durationsValue : durationsValues) {
            currentDurationValue =
                    Integer.parseInt(durationsValue) / (int) DateUtils.SECOND_IN_MILLIS;
            if (inexactSeek && currentDurationValue % 10 == 5) {
                continue;
            }

            displayedDurationValues.add(durationsValue);
            try {
                displayedDescriptionValues.add(String.format(
                        res.getQuantityString(R.plurals.seconds,
                                currentDurationValue),
                        currentDurationValue));
            } catch (final Resources.NotFoundException ignored) {
                // if this happens, the translation is missing,
                // and the english string will be displayed instead
            }
        }

        final ListPreference durations = requirePreference(R.string.seek_duration_key);
        durations.setEntryValues(displayedDurationValues.toArray(new CharSequence[0]));
        durations.setEntries(displayedDescriptionValues.toArray(new CharSequence[0]));
        final int selectedDuration = Integer.parseInt(durations.getValue());
        if (inexactSeek && selectedDuration / (int) DateUtils.SECOND_IN_MILLIS % 10 == 5) {
            final int newDuration = selectedDuration / (int) DateUtils.SECOND_IN_MILLIS + 5;
            durations.setValue(Integer.toString(newDuration * (int) DateUtils.SECOND_IN_MILLIS));

            final Toast toast = Toast
                    .makeText(getContext(),
                            getString(R.string.new_seek_duration_toast, newDuration),
                            Toast.LENGTH_LONG);
            toast.show();
        }
    }

    /**
     * Set up the preferences that allow choosing what the hardware media buttons should do: fill in
     * the entries of the seek durations, and enable them only if the chosen action is a seek.
     */
    private void setupHardwareMediaButtonOptions() {
        setupHardwareMediaButtonOptions(R.string.hardware_previous_action_key,
                R.string.hardware_previous_duration_key);
        setupHardwareMediaButtonOptions(R.string.hardware_next_action_key,
                R.string.hardware_next_duration_key);
        setupHardwareMediaButtonOptions(R.string.hardware_rewind_action_key,
                R.string.hardware_rewind_duration_key);
        setupHardwareMediaButtonOptions(R.string.hardware_fast_forward_action_key,
                R.string.hardware_fast_forward_duration_key);
    }

    private void setupHardwareMediaButtonOptions(@StringRes final int actionKey,
                                                 @StringRes final int durationKey) {
        setupDurationOptions(durationKey, 0, 0);

        final ListPreference action = requirePreference(actionKey);
        final ListPreference duration = requirePreference(durationKey);
        final List<String> seekActions = List.of(getString(R.string.hardware_action_seek),
                getString(R.string.hardware_action_seek_while_held));
        duration.setEnabled(seekActions.contains(action.getValue()));
        action.setOnPreferenceChangeListener((preference, newValue) -> {
            duration.setEnabled(seekActions.contains(newValue));
            return true;
        });
    }

    /**
     * Fill in the entries of the preference that allows choosing how far back playback should
     * resume at most after a pause, and explain in the summary how it works.
     */
    private void setupResumeRewindOptions() {
        setupDurationOptions(R.string.resume_rewind_key,
                R.string.resume_rewind_off, R.string.resume_rewind_up_to);
        final ListPreference resumeRewind = requirePreference(R.string.resume_rewind_key);
        resumeRewind.setSummaryProvider(preference ->
                getString(R.string.resume_rewind_summary, resumeRewind.getEntry()));
    }

    /**
     * Fill in the entries of a list preference whose values are durations in milliseconds.
     *
     * @param key the key of the list preference, which must already have entry values
     * @param zeroEntry the string to show for the value 0, or 0 if it has no special meaning
     * @param durationEntry the string to show for the other values, with a placeholder which will
     *                      be replaced with the localized duration (e.g. "10 seconds"), or 0 to
     *                      show just the localized duration
     */
    private void setupDurationOptions(@StringRes final int key,
                                      @StringRes final int zeroEntry,
                                      @StringRes final int durationEntry) {
        final ListPreference preference = requirePreference(key);
        final CharSequence[] values = preference.getEntryValues();
        final CharSequence[] entries = new CharSequence[values.length];
        for (int i = 0; i < values.length; i++) {
            final int seconds =
                    Integer.parseInt(values[i].toString()) / (int) DateUtils.SECOND_IN_MILLIS;
            final String duration =
                    getResources().getQuantityString(R.plurals.seconds, seconds, seconds);
            if (seconds == 0 && zeroEntry != 0) {
                entries[i] = getString(zeroEntry);
            } else {
                entries[i] = durationEntry == 0 ? duration : getString(durationEntry, duration);
            }
        }
        preference.setEntries(entries);
    }

    @Override
    public void onResume() {
        super.onResume();
        getPreferenceManager().getSharedPreferences()
                .registerOnSharedPreferenceChangeListener(listener);

    }

    @Override
    public void onPause() {
        super.onPause();
        getPreferenceManager().getSharedPreferences()
                .unregisterOnSharedPreferenceChangeListener(listener);
    }
}
