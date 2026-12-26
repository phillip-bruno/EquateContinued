package com.wolfcola.equatecontinued.view;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.pm.PackageInfoCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayoutMediator;
import com.wolfcola.equatecontinued.Calculator;
import com.wolfcola.equatecontinued.R;
import com.wolfcola.equatecontinued.databinding.ActivityCalcBinding;
import com.wolfcola.equatecontinued.databinding.DrawerLayoutBinding;
import com.wolfcola.equatecontinued.view.IdlingResource.SimpleIdlingResource;

import java.util.HashSet;
import java.util.Set;

public class CalcActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {
    @VisibleForTesting
    public static final String PRIVATE_PREF = "equate_app";
    @VisibleForTesting
    public static final String VERSION_KEY = "version_number";
    private static final String TAG = "CalcActivity";

    private DrawerLayoutBinding mDrawerBinding;
    private ActivityCalcBinding mBinding;     //calculator content inside the drawer
    private ResultListFragment mResultListFrag;   //scroll-able history
    private EditTextDisplay mDisplay;      //main display
    private ViewPager2 mUnitTypeViewPager;         //controls and displays UnitType
    //attached to the pager by setupUnitTypePager, null if not attached
    private ViewPager2.OnPageChangeCallback mUnitTypePageCallback;
    private TabLayoutMediator mUnitTypeTabMediator;
    private DynamicTextView mResultPreview;   //Result preview
    private UnitSearchDialogBuilder mSearchDialogBuilder; // Unit search dialog

    // (Used for test) Idling Resource which will be null in production.
    @Nullable
    private SimpleIdlingResource mIdlingResource;

    private CalcViewModel mViewModel;
    //main calculator object
    private Calculator mCalc;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Enable edge-to-edge display -- must be called before setContentView
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        super.onCreate(savedInstanceState);
        mDrawerBinding = DrawerLayoutBinding.inflate(getLayoutInflater());
        mBinding = mDrawerBinding.calcRoot;
        setContentView(mDrawerBinding.getRoot());

        // Apply system bar insets as padding to the calculator content root so it
        // is never obscured by the status bar or navigation bar.
        ViewCompat.setOnApplyWindowInsetsListener(mBinding.getRoot(), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);

        mDrawerBinding.navView.setNavigationItemSelectedListener(this);
        setupDrawerBackHandling();

        //initialize ViewModel (survives configuration changes)
        mViewModel = new ViewModelProvider(this).get(CalcViewModel.class);
        //either get old calc or create a new one
        mCalc = mViewModel.getCalc();

        // Observe ViewModel events from fragments
        mViewModel.getUpdateScreen().observe(this, updateResult -> {
            if (updateResult != null) updateScreen(updateResult);
        });
        mViewModel.getSelectUnitEvent().observe(this, event -> {
            if (event == null) return;
            mViewModel.clearSelectUnitEvent();
            selectUnitAtUnitArrayPos(event.unitPos(), event.unitTypeKey());
        });

        //main result display
        mDisplay = mBinding.textDisplay;
        mResultPreview = mBinding.resultPreview;
        mDisplay.setCalc(mCalc);
        mDisplay.disableSoftInputFromAppearing();


        //we don't want the text view to go to two lines ever. this fixes that
        mResultPreview.setHorizontallyScrolling(true);

        mResultPreview.setOnClickListener(v -> numButtonPressed("="));

        mResultPreview.setOnLongClickListener(v -> {
            CharSequence copiedText = mResultPreview.getText();

            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText(null, copiedText));

            ViewUtils.toast(getString(R.string.copied_text, copiedText), CalcActivity.this);
            return true;
        });

        //keyboard hiding wasn't working on Samsung device, brute force instead
        mDisplay.setOnClickListener(v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(mDisplay.getWindowToken(), 0);
        });

        //hold click will select all text
        mDisplay.setOnLongClickListener(v -> {
            mDisplay.selectAll();
            return false;
        });

        //clicking display will set solve=false, and will make the cursor visible
        mDisplay.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                //once the user clicks on part of the expression, don't want # to delete it
                mCalc.setSolved(false);
                mDisplay.setCursorVisible(true);
                mDisplay.clearHighlighted();
            }
            return false;
        });

        //use fragment manager to make the result list
        FragmentManager fm = getSupportFragmentManager();
        mResultListFrag = (ResultListFragment) fm.findFragmentById(R.id.resultListFragmentContainer);

        if (mResultListFrag == null) {
            mResultListFrag = new ResultListFragment();
            fm.beginTransaction().add(R.id.resultListFragmentContainer, mResultListFrag).commit();
        }


        ButtonManager.setup(mBinding, mCalc, new ButtonManager.Callback() {
            @Override
            public void onButtonPressed(String key) {
                numButtonPressed(key);
            }

            @Override
            public void onResetRequested() {
                resetDialog();
            }

            @Override
            public void onDrawerRequested() {
                mDrawerBinding.getRoot().openDrawer(GravityCompat.START);
            }

            @Override
            public void onUnitViewToggle() {
                setUnitViewVisibility(UnitVisibility.TOGGLE);
            }

            @Override
            public void onRefreshDynamicUnits() {
                mCalc.refreshAllDynamicUnits(true);
            }

            @Override
            public void onPercentButtonSwapped(AnimatedHoldButton button, String newMain, String newSec) {
                ViewUtils.toastLong(getString(R.string.button_changed_to, newMain), CalcActivity.this);
                button.setPrimaryText(newMain);
                button.setSecondaryText(newSec);
                button.invalidate();
            }
        });

        showWhatsNewDialog();
    }

    private void setupUnitTypePager() {
        detachUnitTypePager();
        //the new pager selects its page again
        mViewModel.setPageWaitingForUnit(false);

        //if we have no Unit Types selected from settings, don't show Units view
        if (mCalc.getUnitTypeSize() == 0) {
            setUnitViewVisibility(UnitVisibility.HIDDEN);
            mBinding.unitPager.setAdapter(null);
            return;
        } else {
            setUnitViewVisibility(UnitVisibility.VISIBLE);
        }

        mUnitTypeViewPager = mBinding.unitPager;
        mUnitTypeViewPager.setAdapter(new FragmentStateAdapter(this) {
            @Override
            public int getItemCount() {
                return mCalc.getUnitTypeSize();
            }

            @NonNull
            @Override
            public Fragment createFragment(int pos) {
                return ConvKeysFragment.newInstance(mCalc.getUnitTypeKey(pos));
            }

            //the pager restores fragments by item ID after a rotation, so the ID
            //must not change when the user hides other unit types
            @Override
            public long getItemId(int pos) {
                return getUnitTypeItemId(pos);
            }

            @Override
            public boolean containsItem(long itemId) {
                for (int pos = 0; pos < getItemCount(); pos++)
                    if (getItemId(pos) == itemId) return true;
                return false;
            }
        });

        mBinding.unitTypeTitles.setVisibility(View.VISIBLE);

        mUnitTypeTabMediator = new TabLayoutMediator(mBinding.unitTypeTitles, mUnitTypeViewPager,
                (tab, pos) -> tab.setText(mCalc.getUnitTypeName(pos % mCalc.getUnitTypeSize())));
        mUnitTypeTabMediator.attach();

        //need to tell calc when a new UnitType page is selected
        mUnitTypePageCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int pos) {
                // clear unit selection from current Unit Type before switching
                mCalc.getCurrUnitType().clearUnitSelection();

                //update the calc with current UnitType selection
                boolean isTypeChanged = pos != mCalc.getUnitTypePos();
                mCalc.setCurrentUnitTypePos(pos);

                //if we just switched to a dynamic unit, attempt an update (the
                //pager also selects the current page after a resume, but
                //onResume does the update in that case)
                if (isTypeChanged && mCalc.getCurrUnitType().containsDynamicUnits())
                    mCalc.refreshAllDynamicUnits(false);

                //clear selected unit from adjacent convert key fragment so you
                //a bit of it
                int currUnitTypePos = mUnitTypeViewPager.getCurrentItem();
                clearUnitSelection(currUnitTypePos - 1);
                clearUnitSelection(currUnitTypePos);
                clearUnitSelection(currUnitTypePos + 1);
                mCalc.getCurrUnitType().clearUnitSelection();

                //if this change in UnitType was result of unit-ed result selection,
                // select that unit
                CalcViewModel.UnitSelectEvent pending = mViewModel.getUnitToSelectAfterScroll();
                if (pending != null) {
                    ConvKeysFragment frag = getConvKeyFrag(pos);
                    //the user went to a different page before the scroll ended
                    if (!pending.unitTypeKey().equals(mCalc.getUnitTypeKey(pos)))
                        mViewModel.clearUnitToSelectAfterScroll();
                    else if (frag != null)
                        frag.selectPendingUnit();
                    //the page doesn't exist yet, it selects the unit in onResume
                    else
                        mViewModel.setPageWaitingForUnit(true);
                }

                //clear out the unit in expression if it's now cleared
                updateScreen(true);

                //move the cursor to the right end (helps usability a bit)
                mDisplay.setSelectionToEnd();
            }
        };
        mUnitTypeViewPager.registerOnPageChangeCallback(mUnitTypePageCallback);

        //set page back to the previously selected page
        mUnitTypeViewPager.setCurrentItem(mCalc.getUnitTypePos(), false);
    }

    /**
     * Removes the page callback and the tabs from the unit pager. Without this,
     * each setup adds one more callback, and the older callbacks clear the unit
     * that the first one selected.
     */
    private void detachUnitTypePager() {
        if (mUnitTypePageCallback != null) {
            mBinding.unitPager.unregisterOnPageChangeCallback(mUnitTypePageCallback);
            mUnitTypePageCallback = null;
        }
        if (mUnitTypeTabMediator != null) {
            mUnitTypeTabMediator.detach();
            mUnitTypeTabMediator = null;
        }
    }

    /**
     * Called when any non convert key is pressed
     *
     * @param keyPressed ASCII representation of the key pressed ("1", "=" "*", etc)
     */
    public void numButtonPressed(String keyPressed) {
        //pass button value to CalcActivity to pass to calc
        Calculator.CalculatorResultFlags flags = mCalc.parseKeyPressed(keyPressed);

        if (flags.createDiffUnitDialog) {
            new MaterialAlertDialogBuilder(this)
                    .setMessage(getText(R.string.click_another_unit))
                    .setPositiveButton(android.R.string.ok, null) //null cancels dialog
                    .show();
        }

        //update the result list and do it with the normal scroll (not fast)
        updateScreen(flags.performedSolve);
    }

    /**
     * Helper function to setup the dialog used to reset the calculator.
     */
    private void resetDialog() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(getText(R.string.reset_title))
                .setItems(new CharSequence[]
                                {getText(R.string.reset_clear_history), getText(R.string.reset_factory)},
                        (dialog, which) -> {
                            switch (which) {
                                case 0:
                                    clearHistory();
                                    break;
                                case 1:
                                    new MaterialAlertDialogBuilder(CalcActivity.this)
                                            .setMessage(getText(R.string.reset_factory_msg))
                                            .setPositiveButton(android.R.string.ok, (d, w) -> resetCalculator())
                                            .setNegativeButton(android.R.string.cancel, null)
                                            .show();
                                    break;
                            }
                        })
                .setNegativeButton(android.R.string.cancel, null)
                .create().show();
    }

    /**
     * Clears the history,  updates the screen, and toasts the user
     */
    public void clearHistory() {
        mCalc.clearResultList();

        updateScreen(true);

        ViewUtils.toastCentered(getString(R.string.history_cleared), this);
    }

    /**
     * Perform a full reset of the calculator.  Clears expression, history,
     * preferences, and resets the calculator to original state.
     */
    public void resetCalculator() {
        mCalc.resetCalc();

        SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(this);
        SharedPreferences.Editor editor = preferences.edit();
        editor.clear();
        editor.apply();

        setupUnitTypePager();

        updateScreen(true);

        ViewUtils.toastCentered(getString(R.string.calculator_reset), this);
    }

    /**
     * Helper function to create a show what's new dialog when user first opens
     * this version of the app
     */
    private void showWhatsNewDialog() {
        SharedPreferences sharedPref = getSharedPreferences(PRIVATE_PREF, Context.MODE_PRIVATE);
        int currentVersionNumber = 0;

        int savedVersionNumber = sharedPref.getInt(VERSION_KEY, 0);
        String currentVersionName = "";

        try {
            PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            currentVersionNumber = (int) PackageInfoCompat.getLongVersionCode(pi);
            currentVersionName = pi.versionName;
        } catch (Exception e) {
            Log.e(TAG, "Failed to get version info", e);
        }

        if (currentVersionNumber > savedVersionNumber) {
            LayoutInflater inflater = LayoutInflater.from(this);
            View view = inflater.inflate(R.layout.dialog_whatsnew, null);
            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(this);

            builder.setTitle(getString(R.string.whats_new, currentVersionName))
                    .setMessage(getText(R.string.version_description))
                    .setPositiveButton(android.R.string.ok, (dialog, which) -> dialog.dismiss());

            builder.create().show();

            SharedPreferences.Editor editor = sharedPref.edit();

            editor.putInt(VERSION_KEY, currentVersionNumber);
            editor.apply();
        }
    }


    /**
     * Selects a unit (used by result list via ViewModel)
     */
    public void selectUnitAtUnitArrayPos(int unitPos, String unitTypeKey) {
        int visibleUnitTypeIndex = mCalc.getUnitTypeIndex(unitTypeKey);

        // if Unit Type is not displayed, update prefs to set it as displayed
        boolean isPagerRebuilt = visibleUnitTypeIndex == -1;
        if (isPagerRebuilt) {
            //load in Unit Type arrangement prefs
            SharedPreferences sharedPref = PreferenceManager.getDefaultSharedPreferences(this);
            HashSet<String> selections = new HashSet<>(sharedPref.getStringSet(
                    SettingsActivity.UNIT_TYPE_PREF_KEY, Set.of()));
            selections.add(unitTypeKey);
            sharedPref.edit().putStringSet(
                    SettingsActivity.UNIT_TYPE_PREF_KEY, selections).apply();

            // update the selections in the calculator
            mCalc.setSelectedUnitTypes(selections);
            visibleUnitTypeIndex = mCalc.getUnitTypeIndex(unitTypeKey);

            // update our unit pager to reflect updated prefs
            setupUnitTypePager();

            //the pager starts an update only if the unit type changes, and a
            //hidden unit type can still be the current one
            if (visibleUnitTypeIndex == mCalc.getUnitTypePos()
                    && mCalc.getCurrUnitType().containsDynamicUnits())
                mCalc.refreshAllDynamicUnits(false);
        }
        //if not on right page, scroll there first
        if (visibleUnitTypeIndex != mUnitTypeViewPager.getCurrentItem()) {
            mViewModel.setUnitToSelectAfterScroll(unitPos, unitTypeKey);
            mUnitTypeViewPager.setCurrentItem(visibleUnitTypeIndex);
        } else {
            ConvKeysFragment frag = getConvKeyFrag(mUnitTypeViewPager.getCurrentItem());
            if (frag != null && !isPagerRebuilt && !mViewModel.isPageWaitingForUnit())
                frag.selectUnitAtUnitArrayPos(unitPos);
            else {
                //the page isn't open yet, so replace the unit that it waits for
                mViewModel.setUnitToSelectAfterScroll(unitPos, unitTypeKey);
                //a new pager selects its first page later, which clears the
                //selected unit, so the page must not select the unit before that
                mViewModel.setPageWaitingForUnit(!isPagerRebuilt);
            }
        }
    }

    private void setUnitViewVisibility(UnitVisibility uv) {
        View unitContainer = mBinding.unitContainer;

        if (getResources().getConfiguration().orientation == Configuration.ORIENTATION_PORTRAIT) {
            if (uv == UnitVisibility.HIDDEN || mCalc.getUnitTypeSize() == 0 ||
                    (uv == UnitVisibility.TOGGLE && unitContainer.getVisibility() == View.VISIBLE))
                unitContainer.setVisibility(View.GONE);
            else {
                unitContainer.setVisibility(View.VISIBLE);
                //update the screen to move result list up
                updateScreen(true, true);
            }
        }
    }

    /**
     * Grabs newest data from Calculator, updates the main display, and gives an
     * option to scroll down the result list
     *
     * @param updateResult  pass true to update result list
     * @param instantScroll pass true to scroll instantly, otherwise use animation
     */
    private void updateScreen(boolean updateResult, boolean instantScroll) {
        mDisplay.updateTextFromCalc(); //Update EditText view

        //will preview become visible during this screen update?
        boolean makePreviewVisible = !mCalc.isSolved()
                && !mCalc.isPreviewEmpty() && !mCalc.isUnitSelected();

        //if preview just appeared, move the history list up so the last item
        //doesn't get hidden by the preview
        if (mResultPreview.getVisibility() != View.VISIBLE && makePreviewVisible) {
            updateResult = true;
            instantScroll = true;
        }

        mResultPreview.setVisibility(makePreviewVisible ? View.VISIBLE : View.GONE);

        updatePreviewText(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary, 0));

        //if we hit equals, update result list
        if (updateResult)
            mResultListFrag.refresh(instantScroll);
    }

    /**
     * Grabs newest data from Calculator, updates the main display
     *
     * @param updateResult whether or not to update result
     */
    public void updateScreen(boolean updateResult) {
        //no instant scroll for previous expression
        updateScreen(updateResult, false);

        //see if colored convert button should be not colored (if backspace or
        //clear were pressed, or if expression solved)
        if (!mCalc.isUnitSelected() && mUnitTypeViewPager != null)
            clearUnitSelection(mUnitTypeViewPager.getCurrentItem());
    }

    private void updatePreviewText(int suffixColor) {
        mResultPreview.setText(mCalc.getPreviewText(suffixColor));
    }

    /**
     * Clear the unit selection for unit type fragment at position pos
     *
     * @param unitTypeFragPos the position of the desired unit type fragment
     *                        from which to clear selected units
     */
    private void clearUnitSelection(int unitTypeFragPos) {
        ConvKeysFragment currFragAtPos = getConvKeyFrag(unitTypeFragPos);
        if (currFragAtPos != null)
            currFragAtPos.clearButtonSelection();
    }

    /**
     * Helper function to return the convert key fragment at position pos
     *
     * @param pos the position of the desired convert key fragment
     * @return will return the fragment or null if it doesn't exist at that position
     */
    private ConvKeysFragment getConvKeyFrag(int pos) {
        if (mUnitTypeViewPager.getAdapter() == null) return null;
        //make sure we aren't trying to access an invalid page fragment
        if (pos < mUnitTypeViewPager.getAdapter().getItemCount() && pos >= 0) {
            return (ConvKeysFragment) getSupportFragmentManager()
                    .findFragmentByTag("f" + getUnitTypeItemId(pos));
        } else return null;
    }

    /**
     * Stable ID of the visible unit type at position pos, for the pager
     */
    private long getUnitTypeItemId(int pos) {
        return mCalc.getUnitTypeKey(pos).hashCode();
    }

    /**
     * Called when an item in the navigation menu drawer is selected
     *
     * @param item that is selected
     */
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        // Handle navigation view item clicks here.
        int id = item.getItemId();

        if (id == R.id.nav_find) {
            if (mSearchDialogBuilder == null) {
                mSearchDialogBuilder = new UnitSearchDialogBuilder(mCalc.getUnitTypeList());
            }

            mSearchDialogBuilder.buildDialog(this,
                    getString(R.string.find_unit),
                    mIdlingResource,
                    (parent, view, position, searchId) -> {
                        mSearchDialogBuilder.cancelDialog();
                        UnitSearchItem searchItem = mSearchDialogBuilder.getItem(position);
                        selectUnitAtUnitArrayPos(searchItem.getUnitPosition(), searchItem.getUnitTypeKey());
                    });
        } else if (id == R.id.nav_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else if (id == R.id.nav_about) {
            PackageInfo pInfo;
            String version = "unknown";
            try {
                pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
                version = pInfo.versionName;
            } catch (PackageManager.NameNotFoundException e) {
                Log.e(TAG, "Failed to get version info", e);
            }

            new MaterialAlertDialogBuilder(this)
                    .setTitle(getText(R.string.about_title))
                    .setMessage(getText(R.string.about_version) + version +
                            "\n\n" + getText(R.string.about_message))
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        }

        mDrawerBinding.getRoot().closeDrawer(GravityCompat.START);
        return true;
    }

    /**
     * Back closes the nav drawer while it's open, otherwise falls through to
     * the default behavior
     */
    private void setupDrawerBackHandling() {
        DrawerLayout drawer = mDrawerBinding.getRoot();
        OnBackPressedCallback closeDrawer = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                drawer.closeDrawer(GravityCompat.START);
            }
        };
        getOnBackPressedDispatcher().addCallback(this, closeDrawer);
        drawer.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(@NonNull View drawerView) {
                closeDrawer.setEnabled(true);
            }

            @Override
            public void onDrawerClosed(@NonNull View drawerView) {
                closeDrawer.setEnabled(false);
            }
        });
        //drawer may be restored open after a rotation without firing onDrawerOpened
        drawer.post(() -> closeDrawer.setEnabled(drawer.isDrawerOpen(GravityCompat.START)));
    }

    @Override
    public void onPause() {
        super.onPause();
        try {
            Calculator.getCalculator(this).saveState();
        } catch (Exception e) {
            Log.e(TAG, "Failed to save calculator state", e);
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        //load in Unit Type arrangement prefs
        SharedPreferences sharedPref = PreferenceManager.getDefaultSharedPreferences(this);
        Set<String> selections = sharedPref.getStringSet(
                SettingsActivity.UNIT_TYPE_PREF_KEY, null);

        // determine if user changed the configuration of the Unit Types
        mCalc.setSelectedUnitTypes(selections);

        //if the user left during a page scroll, don't select that unit later
        mViewModel.clearUnitToSelectAfterScroll();

        setupUnitTypePager();

        //the position is -1 if the current unit type is hidden
        if (mCalc.getUnitTypePos() != -1 && mCalc.getCurrUnitType().containsDynamicUnits())
            mCalc.refreshAllDynamicUnits(false);

        //only set display to Equate if no expression is there yet
        if (mCalc.toString().equals("") && mCalc.getResultList().size() == 0) {
            mDisplay.setText(R.string.app_name);
            mDisplay.setCursorVisible(false);
        } else {
            mDisplay.setSelectionToEnd();
            //pull ListFrag's focus, to be sure EditText's cursor blinks when app starts
            mDisplay.requestFocus();
        }

    }

    /**
     * Creates and returns the {@link SimpleIdlingResource} used by Espresso tests.
     */
    @VisibleForTesting(otherwise = VisibleForTesting.PACKAGE_PRIVATE)
    @NonNull
    public SimpleIdlingResource getIdlingResource() {
        if (mIdlingResource == null) {
            mIdlingResource = new SimpleIdlingResource();
        }
        return mIdlingResource;
    }

    public enum UnitVisibility {VISIBLE, HIDDEN, TOGGLE}
}
