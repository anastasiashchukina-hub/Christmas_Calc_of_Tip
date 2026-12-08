package com.example.christmascalculator;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.christmascalculator.databinding.ActivityAboutAppBinding;
import com.example.christmascalculator.databinding.ActivityAboutAuthorBinding;
import com.example.christmascalculator.databinding.ActivityCalculatorBinding;
import com.example.christmascalculator.databinding.ActivityHistoryBinding;
import com.example.christmascalculator.databinding.ActivityResultBinding;
import com.example.christmascalculator.databinding.ActivitySplashBinding;
import com.example.christmascalculator.databinding.ItemHistoryBinding;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_SCREEN = "state_screen";
    private static final String STATE_PERCENT = "state_percent";
    private static final String STATE_RESULT_BILL = "state_result_bill";
    private static final String STATE_RESULT_PERCENT = "state_result_percent";
    private static final String STATE_RESULT_PEOPLE = "state_result_people";
    private static final String STATE_RESULT_TIME = "state_result_time";

    private static final String PREFS_NAME = "tip_history_prefs";
    private static final String KEY_ITEMS = "history_items";
    private static final int MAX_ITEMS = 100;
    private static final BigDecimal MAX_BILL = new BigDecimal("1000000000");
    private static final int MIN_CUSTOM_PERCENT = 1;
    private static final int MAX_CUSTOM_PERCENT = 99;
    private static final int MIN_PEOPLE = 2;
    private static final int MAX_PEOPLE = 99;

    private static final int MENU_CALCULATOR = 0;
    private static final int MENU_HISTORY = 1;
    private static final int MENU_AUTHOR = 2;
    private static final int MENU_ABOUT_APP = 3;

    private enum Screen {
        SPLASH, CALCULATOR, RESULT, HISTORY, ABOUT_APP, ABOUT_AUTHOR
    }

    private Screen currentScreen = Screen.SPLASH;
    private int selectedPercent = 15;
    private String resultBill = "";
    private int resultPercent = 15;
    private int resultPeople = 0;
    private long resultTime = 0;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentScreen == Screen.SPLASH || currentScreen == Screen.CALCULATOR) {
                    finish();
                } else {
                    showScreen(Screen.CALCULATOR);
                }
            }
        });

        if (savedInstanceState != null) {
            selectedPercent = savedInstanceState.getInt(STATE_PERCENT, 15);
            resultBill = savedInstanceState.getString(STATE_RESULT_BILL, "");
            resultPercent = savedInstanceState.getInt(STATE_RESULT_PERCENT, 15);
            resultPeople = savedInstanceState.getInt(STATE_RESULT_PEOPLE, 0);
            resultTime = savedInstanceState.getLong(STATE_RESULT_TIME, 0);
            String name = savedInstanceState.getString(STATE_SCREEN, Screen.SPLASH.name());
            showScreen(Screen.valueOf(name));
        } else {
            showScreen(Screen.SPLASH);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SCREEN, currentScreen.name());
        outState.putInt(STATE_PERCENT, selectedPercent);
        outState.putString(STATE_RESULT_BILL, resultBill);
        outState.putInt(STATE_RESULT_PERCENT, resultPercent);
        outState.putInt(STATE_RESULT_PEOPLE, resultPeople);
        outState.putLong(STATE_RESULT_TIME, resultTime);
    }

    private void showScreen(Screen screen) {
        currentScreen = screen;
        switch (screen) {
            case SPLASH:
                showSplash();
                break;
            case CALCULATOR:
                showCalculator();
                break;
            case RESULT:
                showResult();
                break;
            case HISTORY:
                showHistory();
                break;
            case ABOUT_APP:
                showAboutApp();
                break;
            case ABOUT_AUTHOR:
                showAboutAuthor();
                break;
        }
    }

    private void navigate(Screen screen) {
        if (screen != currentScreen) {
            showScreen(screen);
        }
    }

    private void showSplash() {
        ActivitySplashBinding b = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnContinue.setOnClickListener(v -> showScreen(Screen.CALCULATOR));
    }

    private void showCalculator() {
        ActivityCalculatorBinding b = ActivityCalculatorBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        updatePercentSelection(b);

        b.layoutTip10.setOnClickListener(v -> selectChip(b, 10));
        b.layoutTip15.setOnClickListener(v -> selectChip(b, 15));
        b.layoutTip20.setOnClickListener(v -> selectChip(b, 20));

        b.etCustomPercent.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updatePercentSelection(b);
            }
        });

        b.btnCalculate.setOnClickListener(v -> calculate(b));

        setupMenu(b.btnMenu);
        setupInfo(b.btnInfo);
        setupBottomNav(b.navBar.navCalculator, b.navBar.navAuthor, b.navBar.navHistory);
    }

    private void selectChip(ActivityCalculatorBinding b, int percent) {
        selectedPercent = percent;
        b.etCustomPercent.setText("");   // это вызовет updatePercentSelection через TextWatcher
        updatePercentSelection(b);       // на случай, если поле уже было пустым
        hideKeyboard();
    }

    private void updatePercentSelection(ActivityCalculatorBinding b) {
        boolean customTyped = b.etCustomPercent.getText().length() > 0;
        applyChipStyle(b.tvTip10, !customTyped && selectedPercent == 10);
        applyChipStyle(b.tvTip15, !customTyped && selectedPercent == 15);
        applyChipStyle(b.tvTip20, !customTyped && selectedPercent == 20);
    }

    private void applyChipStyle(TextView circle, boolean selected) {
        if (selected) {
            circle.setBackgroundResource(R.drawable.shape_circle_dark_red);
            circle.setTextColor(ContextCompat.getColor(this, R.color.bg_cream));
        } else {
            circle.setBackgroundResource(R.drawable.shape_circle_green);
            circle.setTextColor(ContextCompat.getColor(this, R.color.text_brown));
        }
    }

    private void calculate(ActivityCalculatorBinding b) {
        BigDecimal bill = parseBill(b.etBill.getText().toString());
        if (bill == null) {
            Toast.makeText(this, R.string.error_bill, Toast.LENGTH_SHORT).show();
            return;
        }

        int percent = selectedPercent;
        String customText = b.etCustomPercent.getText().toString().trim();
        if (!customText.isEmpty()) {
            Integer custom = parseCustomPercent(customText);
            if (custom == null) {
                Toast.makeText(this, R.string.error_percent, Toast.LENGTH_SHORT).show();
                return;
            }
            percent = custom;
        }

        BigDecimal tip = calculateTip(bill, percent);
        BigDecimal total = calculateTotal(bill, tip);
        long now = System.currentTimeMillis();

        addToHistory(new HistoryItem(
                percent,
                bill.toPlainString(),
                tip.toPlainString(),
                total.toPlainString(),
                now,
                0,
                ""));

        hideKeyboard();

        resultBill = bill.toPlainString();
        resultPercent = percent;
        resultPeople = 0;
        resultTime = now;
        showScreen(Screen.RESULT);
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
            }
        }
    }

    private void showResult() {
        BigDecimal bill = parseBill(resultBill);
        if (bill == null) {
            showScreen(Screen.CALCULATOR);
            return;
        }

        ActivityResultBinding b = ActivityResultBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        BigDecimal tip = calculateTip(bill, resultPercent);
        BigDecimal total = calculateTotal(bill, tip);

        b.tvResultBill.setText(formatWithSpace(bill));
        b.tvResultTipPercent.setText(getString(R.string.result_tip_percent_format, resultPercent));
        b.tvResultTip.setText(formatWithSpace(tip));

        if (resultPeople >= MIN_PEOPLE) {
            BigDecimal perPerson = splitTotal(total, resultPeople);
            b.layoutSplit.setVisibility(View.GONE);
            b.tvSplitInfo.setVisibility(View.VISIBLE);
            b.tvSplitInfo.setText(getResources().getQuantityString(
                    R.plurals.result_split_info, resultPeople, resultPeople));
            b.tvResultTotalLabel.setText(R.string.result_total_per_person);
            b.tvResultTotal.setText(formatWithSpace(perPerson));
        } else {
            b.layoutSplit.setVisibility(View.VISIBLE);
            b.tvSplitInfo.setVisibility(View.GONE);
            b.tvResultTotalLabel.setText(R.string.result_total);
            b.tvResultTotal.setText(formatWithSpace(total));
            b.btnSplit.setOnClickListener(v -> splitBill(b, total));
        }

        b.btnNewCalculation.setOnClickListener(v -> showScreen(Screen.CALCULATOR));

        setupMenu(b.btnMenu);
        setupInfo(b.btnInfo);
        setupBottomNav(b.navBar.navCalculator, b.navBar.navAuthor, b.navBar.navHistory);
    }


    private void splitBill(ActivityResultBinding b, BigDecimal total) {
        int people;
        try {
            people = Integer.parseInt(b.etPeople.getText().toString().trim());
        } catch (NumberFormatException e) {
            people = 0;
        }
        if (people < MIN_PEOPLE || people > MAX_PEOPLE) {
            Toast.makeText(this, R.string.error_people, Toast.LENGTH_SHORT).show();
            return;
        }

        BigDecimal perPerson = splitTotal(total, people);
        updateHistorySplit(resultTime, people, perPerson.toPlainString());

        hideKeyboard();
        resultPeople = people;
        showScreen(Screen.RESULT);
    }

    private void showHistory() {
        ActivityHistoryBinding b = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        fillHistory(b);

        b.btnClearHistory.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle(R.string.dialog_clear_title)
                        .setMessage(R.string.dialog_clear_message)
                        .setPositiveButton(R.string.dialog_clear_yes, (dialog, which) -> {
                            clearHistory();
                            fillHistory(b);
                        })
                        .setNegativeButton(R.string.dialog_clear_no, null)
                        .show());

        setupMenu(b.btnMenu);
        setupBottomNav(b.navBar.navCalculator, b.navBar.navAuthor, b.navBar.navHistory);
    }

    private void fillHistory(ActivityHistoryBinding b) {
        b.layoutHistoryList.removeAllViews();
        List<HistoryItem> items = loadHistory();

        b.tvHistoryEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);

        for (HistoryItem item : items) {
            ItemHistoryBinding card = ItemHistoryBinding.inflate(
                    getLayoutInflater(), b.layoutHistoryList, false);

            int cardBackground;
            int circleBackground;
            if (item.percent <= 10) {
                cardBackground = R.drawable.bg_card_history_pink;
                circleBackground = R.drawable.shape_circle_pink;
            } else if (item.percent <= 15) {
                cardBackground = R.drawable.bg_card_history_green;
                circleBackground = R.drawable.shape_circle_green;
            } else {
                cardBackground = R.drawable.bg_card_history_mixed;
                circleBackground = R.drawable.shape_circle_green;
            }
            card.getRoot().setBackgroundResource(cardBackground);
            card.tvHistoryPercent.setBackgroundResource(circleBackground);
            card.tvHistoryPercent.setText(getString(R.string.percent_format, item.percent));

            card.tvHistoryAmount.setText(formatWithSpace(new BigDecimal(item.bill)));
            card.tvHistoryTip.setText(getString(R.string.history_tip_format,
                    formatShort(new BigDecimal(item.tip))));
            if (item.people >= MIN_PEOPLE && !item.perPerson.isEmpty()) {
                card.tvHistoryTotal.setText(getString(R.string.history_total_split_format,
                        formatShort(new BigDecimal(item.perPerson))));
            } else {
                card.tvHistoryTotal.setText(getString(R.string.history_total_format,
                        formatShort(new BigDecimal(item.total))));
            }

            Date date = new Date(item.timestamp);
            card.tvHistoryDate.setText(dateFormat.format(date));
            card.tvHistoryTime.setText(timeFormat.format(date));

            b.layoutHistoryList.addView(card.getRoot());
        }
    }

    private void showAboutApp() {
        ActivityAboutAppBinding b = ActivityAboutAppBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        setupMenu(b.btnMenu);
        setupBottomNav(b.navBar.navCalculator, b.navBar.navAuthor, b.navBar.navHistory);
    }

    private void showAboutAuthor() {
        ActivityAboutAuthorBinding b = ActivityAboutAuthorBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.btnBack.setOnClickListener(v -> showScreen(Screen.CALCULATOR));

        setupBottomNav(b.navBar.navCalculator, b.navBar.navAuthor, b.navBar.navHistory);
    }

    private void setupBottomNav(View calculator, View author, View history) {
        calculator.setOnClickListener(v -> navigate(Screen.CALCULATOR));
        author.setOnClickListener(v -> navigate(Screen.ABOUT_AUTHOR));
        history.setOnClickListener(v -> navigate(Screen.HISTORY));
    }

    private void setupInfo(View infoButton) {
        infoButton.setOnClickListener(v -> navigate(Screen.ABOUT_APP));
    }

    private void setupMenu(View menuButton) {
        menuButton.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(this, menuButton);
            popup.getMenu().add(0, MENU_CALCULATOR, 0, R.string.menu_calculator);
            popup.getMenu().add(0, MENU_HISTORY, 1, R.string.menu_history);
            popup.getMenu().add(0, MENU_AUTHOR, 2, R.string.menu_author);
            popup.getMenu().add(0, MENU_ABOUT_APP, 3, R.string.menu_about_app);
            popup.setOnMenuItemClickListener(item -> {
                switch (item.getItemId()) {
                    case MENU_CALCULATOR:
                        navigate(Screen.CALCULATOR);
                        break;
                    case MENU_HISTORY:
                        navigate(Screen.HISTORY);
                        break;
                    case MENU_AUTHOR:
                        navigate(Screen.ABOUT_AUTHOR);
                        break;
                    case MENU_ABOUT_APP:
                        navigate(Screen.ABOUT_APP);
                        break;
                }
                return true;
            });
            popup.show();
        });
    }

    private static BigDecimal parseBill(String text) {
        if (text == null) {
            return null;
        }
        String clean = text.trim().replace(',', '.');
        if (clean.isEmpty()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(clean);
            if (value.signum() <= 0 || value.compareTo(MAX_BILL) > 0) {
                return null;
            }
            return value.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseCustomPercent(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            if (value < MIN_CUSTOM_PERCENT || value > MAX_CUSTOM_PERCENT) {
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static BigDecimal splitTotal(BigDecimal total, int people) {
        return total.divide(BigDecimal.valueOf(people), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal calculateTip(BigDecimal bill, int percent) {
        return bill.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal calculateTotal(BigDecimal bill, BigDecimal tip) {
        return bill.add(tip).setScale(2, RoundingMode.HALF_UP);
    }

    private static String formatWithSpace(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace(".", ", ");
    }

    private static String formatShort(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP).toPlainString().replace(".", ",");
    }

    private static class HistoryItem {
        final int percent;
        final String bill;
        final String tip;
        final String total;
        final long timestamp;
        final int people;
        final String perPerson;

        HistoryItem(int percent, String bill, String tip, String total, long timestamp,
                    int people, String perPerson) {
            this.percent = percent;
            this.bill = bill;
            this.tip = tip;
            this.total = total;
            this.timestamp = timestamp;
            this.people = people;
            this.perPerson = perPerson;
        }
    }

    private List<HistoryItem> loadHistory() {
        List<HistoryItem> result = new ArrayList<>();
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_ITEMS, "[]");
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                result.add(new HistoryItem(
                        o.getInt("percent"),
                        o.getString("bill"),
                        o.getString("tip"),
                        o.getString("total"),
                        o.getLong("time"),
                        o.optInt("people", 0),
                        o.optString("perPerson", "")));
            }
        } catch (JSONException e) {

        }
        return result;
    }

    private void addToHistory(HistoryItem item) {
        List<HistoryItem> items = loadHistory();
        items.add(0, item);
        while (items.size() > MAX_ITEMS) {
            items.remove(items.size() - 1);
        }
        saveHistory(items);
    }

    private void updateHistorySplit(long timestamp, int people, String perPerson) {
        List<HistoryItem> items = loadHistory();
        for (int i = 0; i < items.size(); i++) {
            HistoryItem old = items.get(i);
            if (old.timestamp == timestamp) {
                items.set(i, new HistoryItem(old.percent, old.bill, old.tip, old.total,
                        old.timestamp, people, perPerson));
                break;
            }
        }
        saveHistory(items);
    }

    private void clearHistory() {
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_ITEMS)
                .apply();
    }

    private void saveHistory(List<HistoryItem> items) {
        JSONArray array = new JSONArray();
        try {
            for (HistoryItem item : items) {
                JSONObject o = new JSONObject();
                o.put("percent", item.percent);
                o.put("bill", item.bill);
                o.put("tip", item.tip);
                o.put("total", item.total);
                o.put("time", item.timestamp);
                o.put("people", item.people);
                o.put("perPerson", item.perPerson);
                array.put(o);
            }
        } catch (JSONException e) {
            return;
        }
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ITEMS, array.toString())
                .apply();
    }
}
