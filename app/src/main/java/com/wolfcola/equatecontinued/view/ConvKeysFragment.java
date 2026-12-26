package com.wolfcola.equatecontinued.view;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.wolfcola.equatecontinued.Calculator;
import com.wolfcola.equatecontinued.R;
import com.wolfcola.equatecontinued.databinding.FragmentConvertKeysBinding;
import com.wolfcola.equatecontinued.unit.UnitHistCurrency;
import com.wolfcola.equatecontinued.unit.UnitType;
import com.wolfcola.equatecontinued.unit.UnitType.OnConvertKeyUpdateFinishedListener;

import java.util.ArrayList;
import java.util.function.IntConsumer;

public class ConvKeysFragment extends Fragment implements OnConvertKeyUpdateFinishedListener {

    private static final int SEARCH_DIALOG_MIN_SIZE = 30;
    //used for the extra
    //TODO use getPackageName() instead
    private static final String EXTRA_UNIT_TYPE_KEY = "com.wolfcola.equatecontinued.unit_type_key";
    private CalcViewModel mViewModel;
    //holds UnitType for this fragment aka series of convert buttons
    private UnitType mUnitType;
    private ArrayList<Button> mConvButton;
    private Button mMoreButton;
    private int mNumConvButtons;

    /**
     * @param unitTypeKey key of the unit type to show. This is not the position,
     *                    because the position changes when the user hides unit types
     *                    and the fragment manager can restore an old fragment.
     */
    public static ConvKeysFragment newInstance(String unitTypeKey) {
        Bundle args = new Bundle();
        args.putString(EXTRA_UNIT_TYPE_KEY, unitTypeKey);

        ConvKeysFragment fragment = new ConvKeysFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mViewModel = new ViewModelProvider(requireActivity()).get(CalcViewModel.class);

        String key = getArguments().getString(EXTRA_UNIT_TYPE_KEY);

        mUnitType = mViewModel.getCalc().getUnitType(key);
        mUnitType.setDynamicUnitCallback(this);
    }

    @Override
    public void onResume() {
        super.onResume();
        colorSelectedButton();
        //if the pager didn't select this page yet, it would clear the unit later
        if (mViewModel.isPageWaitingForUnit())
            selectPendingUnit();
    }

    /**
     * Selects the unit that waits for this page, if there is one
     */
    public void selectPendingUnit() {
        CalcViewModel.UnitSelectEvent pending = mViewModel.getUnitToSelectAfterScroll();
        if (pending == null || !pending.unitTypeKey()
                .equals(getArguments().getString(EXTRA_UNIT_TYPE_KEY)))
            return;

        mViewModel.clearUnitToSelectAfterScroll();
        selectUnitAtUnitArrayPos(pending.unitPos());
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup parent, Bundle savedInstanceState) {
        FragmentConvertKeysBinding binding =
                FragmentConvertKeysBinding.inflate(inflater, parent, false);
        Button[] convertButtons = {
                binding.convertButton1, binding.convertButton2, binding.convertButton3,
                binding.convertButton4, binding.convertButton5, binding.convertButton6,
                binding.convertButton7, binding.convertButton8, binding.convertButton9,
                binding.convertButton10};

        mConvButton = new ArrayList<>();

        mNumConvButtons = convertButtons.length;

        //if we have more than 10 unit buttons, replace last convert button with a more button
        if (mUnitType.size() > convertButtons.length) {
            mNumConvButtons = mNumConvButtons - 1;

            mMoreButton = convertButtons[mNumConvButtons];

            mMoreButton.setText(getText(R.string.more_button));

            mMoreButton.setOnClickListener(view -> pickUnit(getText(R.string.select_unit),
                    getText(R.string.more_button_search_hint), this::clickUnitButton));
        }


        for (int i = 0; i < mNumConvButtons; i++) {
            Button button = convertButtons[i];

            //add ellipses for long press
            if (mUnitType.size() > mNumConvButtons)
                ((SecondaryTextButton) button).setSecondaryText((String) getText(R.string.ellipsis));

            //if this is a currency-type unit, enable a spin indicator so the
            //update progress can be shown in a corner without covering the
            //unit name, keeping the button usable during the update
            if (mUnitType.containsDynamicUnits())
                ((SecondaryTextButton) button).setSpinIndicatorEnabled(true);

            //add to our list of convert buttons
            mConvButton.add(button);

            //if button is empty, don't create OnClickListener for it
            if (mUnitType.getUnitDisplayName(i).equals(""))
                continue;

            refreshButtonText(i);

            final int buttonPos = i;
            button.setOnClickListener(view -> clickUnitButton(buttonPos));

            button.setOnLongClickListener(view -> {
                //if there are less units to display than slots, move on
                if (mUnitType.size() <= mNumConvButtons) return true;

                String title = getText(R.string.word_Change)
                        + " " + mUnitType.getUnit(buttonPos).getAbbreviation()
                        + " " + getText(R.string.word_button)
                        + " " + getText(R.string.word_to) + ":";

                pickUnit(title, title, pickedPos -> {
                    //the swap can move the selected unit, so remove the highlight
                    //before the swap and show the selection again after it
                    clearButtonSelection();
                    mUnitType.swapUnits(buttonPos, pickedPos);
                    clearButtonSelection();
                    colorSelectedButton();
                });
                //consume the event so the release does not also select the unit
                return true;
            });
        }
        return binding.getRoot();
    }

    /**
     * Used by parent activity to select a unit within this fragment
     *
     * @param unitPos the position of Unit selected
     */
    public void selectUnitAtUnitArrayPos(int unitPos) {
        //unitPos will be -1 if it wasn't found
        if (unitPos != -1 && mUnitType != null)
            clickUnitButton(mUnitType.findButtonPositionforUnitArrayPos(unitPos));
    }

    /**
     * Shows a dialog to select a unit. Unit types with many units get a list of
     * all units with a search field, others get a list of the units that are not
     * on the screen.
     *
     * @param listTitle    title of the list without a search field
     * @param searchHint   hint in the search field
     * @param onUnitPicked gets the button position of the selected unit
     */
    private void pickUnit(CharSequence listTitle, CharSequence searchHint, IntConsumer onUnitPicked) {
        if (mUnitType.size() > SEARCH_DIALOG_MIN_SIZE) {
            UnitSearchDialogBuilder searchDialog = new UnitSearchDialogBuilder(mUnitType);
            searchDialog.buildDialog(requireActivity(), searchHint, (adapterView, itemView, position, id) -> {
                searchDialog.cancelDialog();
                onUnitPicked.accept(mUnitType.findButtonPositionforUnitArrayPos(
                        searchDialog.getItem(position).getUnitPosition()));
            });
        } else {
            new MaterialAlertDialogBuilder(requireActivity())
                    .setTitle(listTitle)
                    .setItems(mUnitType.getUndisplayedUnitNames(mNumConvButtons),
                            (dialog, item) -> onUnitPicked.accept(item + mNumConvButtons))
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
        }
    }

    public void refreshAllButtonsText() {
        for (int i = 0; i < mConvButton.size(); i++) {
            refreshButtonText(i);
        }
    }

    private void refreshButtonText(int buttonPos) {
        //the code below does not refresh the button of the selected unit
        refreshSpinIndicator(buttonPos);
        if (mUnitType.isUnitSelected()) {
            if (buttonPos != mUnitType.getCurrUnitButtonPos()) {
                // fixes a bug - make sure fragment is loaded before getting resources
                if (!isAdded())
                    return;
                refreshButtonText(getResources()
                        .getString(R.string.convert_arrow), buttonPos);
            }
            setSelectedButtonHighlight(true);
        } else {
            refreshButtonText("", buttonPos);
        }
    }

    private void refreshButtonText(String textPrefix, int buttonPos) {
        //if trying to update historical curr text and button not on screen, move on
        if (buttonPos >= mNumConvButtons)
            return;

        String displayText = mUnitType.getUnitDisplayName(buttonPos);
        if (displayText.equals(""))
            return;
        displayText = textPrefix + displayText;

        refreshSpinIndicator(buttonPos);

        Button button = mConvButton.get(buttonPos);

        button.setText(displayText);

        //accent the text color of the button
        button.setHovered(!textPrefix.equals(""));

        //TODO crude method here, since this is called 10x times and only needs
        //to be called once
        if (mMoreButton != null)
            mMoreButton.setHovered(!textPrefix.equals(""));
    }

    /**
     * During a dynamic unit update, spin the corner indicator instead of
     * replacing the unit name with "Updating", so the buttons remain readable
     * and usable with the previous rates
     */
    private void refreshSpinIndicator(int buttonPos) {
        if (buttonPos < mNumConvButtons && mUnitType.containsDynamicUnits())
            ((SecondaryTextButton) mConvButton.get(buttonPos))
                    .setSpinning(mUnitType.isUpdating() && mUnitType.isUnitDynamic(buttonPos));
    }

    /**
     * Used to pass selected unit to the UnitType model class
     *
     * @param buttonPos the position in the list of buttons to select
     */
    private void clickUnitButton(final int buttonPos) {
        //pop open selection dialog for historical units
        if (mUnitType.isUnitHistorical(buttonPos)) {
            UnitHistCurrency uhc = (UnitHistCurrency) mUnitType.getUnit(buttonPos);
            AlertDialog.Builder builder = new MaterialAlertDialogBuilder(getActivity());
            builder.setTitle(getText(R.string.historical_dialog_title));
            builder.setSingleChoiceItems(uhc.getPossibleYearsReversed(), uhc.getReversedYearIndex(),
                    (dialog, item) -> {
                        dialog.dismiss();
                        UnitHistCurrency uhc2 = (UnitHistCurrency) mUnitType.getUnit(buttonPos);
                        uhc2.setYearIndexReversed(item);
                        refreshButtonText(buttonPos);
                        tryConvert(buttonPos);
                    });
            //null seems to do the same as canceling the dialog
            builder.setNegativeButton(android.R.string.cancel, null);
            AlertDialog alert = builder.create();
            alert.show();
        }
        //for historical units, only perform after dialog is gone
        else
            tryConvert(buttonPos);
    }

    private void tryConvert(int buttonPos) {
        //Clear color and arrows from previously selected convert buttons
        clearButtonSelection();

        //Set select unit, also this will potentially call convert if we already have a selected unit
        boolean requestConvert = mUnitType.selectUnit(buttonPos);

        Calculator calc = mViewModel.getCalc();
        //unit previously selected, we pressed another, do a convert
        if (requestConvert) {
            calc.convertFromTo(mUnitType.getPrevUnit(), mUnitType.getCurrUnit());
            clearButtonSelection();
        }
        //unit not previously selected, now select one
        else if (mUnitType.isUnitSelected()) {
            // clear out solved flag
            calc.setSolved(false);
            //if expression was blank, add a highlighted "1"
            if (calc.isExpressionEmpty()) {
                //add in a 1 for user's convenience
                calc.parseKeyPressed("1");
                //highlight it
                calc.setSelection(0, calc.toString().length());
            }
            colorSelectedButton();
        }

        //always update screen to add/remove unit from expression
        mViewModel.requestScreenUpdate(true);
    }

    private void colorSelectedButton() {
        //is null when app's onResume calls it (convertkey's onCreate called after activity's onResume)
        if (mUnitType == null)
            return;

        if (mUnitType.isUnitSelected()) {
            for (int i = 0; i < mConvButton.size(); i++) {
                if (i != mUnitType.getCurrUnitButtonPos()) {
                    refreshButtonText(getResources().getString(R.string.convert_arrow), i);
                }
            }
            setSelectedButtonHighlight(true);
        }
    }

    /**
     * Clears the button unit selection
     */
    public void clearButtonSelection() {
        //function may be called before convert key array built, in which case, leave
        if (mConvButton == null) return;

        //remove arrows
        for (int i = 0; i < mConvButton.size(); i++) {
            refreshButtonText("", i);
        }

        //Clear color from previously selected convert button
        setSelectedButtonHighlight(false);
    }

    private void setSelectedButtonHighlight(boolean highlighted) {
        //Don't color if "More" button was selected
        if (mUnitType.getCurrUnitButtonPos() < mNumConvButtons) {
            int currButtonPos = mUnitType.getCurrUnitButtonPos();
            //if no button is selected, return
            if (currButtonPos == -1)
                return;
            // this fixes a bug when currency is selected and app leaves, and we
            // reload, currency is still selected and this is a null pointer
            if (currButtonPos >= mConvButton.size())
                return;

            //set the current button to highlighted or not
            mConvButton.get(currButtonPos).setSelected(highlighted);
        }
    }


}
